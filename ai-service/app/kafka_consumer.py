"""Consumes education.knowledge.events and builds/updates the RAG index. Idempotent by
construction at two levels: `processed_events` rejects an exact duplicate delivery outright, and
`indexing._upsert_chunks`'s logical-key upsert makes re-processing the same content safe even if
that check were ever bypassed (e.g. an explicit admin re-index). A consumer failure never
crashes the service -- it is logged and the service keeps serving its other routes, matching
AGENTS.md's AI-is-not-a-single-point-of-failure principle applied to this service's own
infrastructure, not just model calls."""
import asyncio
import json
import logging

from aiokafka import AIOKafkaConsumer, AIOKafkaProducer

from app import db, indexing
from app.config import (
    KAFKA_BROKERS,
    KAFKA_CONSUMER_GROUP,
    KNOWLEDGE_EVENTS_DLT_TOPIC,
    KNOWLEDGE_EVENTS_TOPIC,
)

logger = logging.getLogger(__name__)

_HANDLERS = {
    "ConceptPublished": indexing.index_concept,
    "ResourcePublished": indexing.index_resource,
}
_MAX_ATTEMPTS = 3
_RETRY_DELAY_SECONDS = 2
_START_TIMEOUT_SECONDS = 15


class KnowledgeEventConsumer:
    def __init__(self) -> None:
        self._consumer: AIOKafkaConsumer | None = None
        self._producer: AIOKafkaProducer | None = None
        self._task: asyncio.Task | None = None

    async def start(self) -> None:
        try:
            self._consumer = AIOKafkaConsumer(
                KNOWLEDGE_EVENTS_TOPIC,
                bootstrap_servers=KAFKA_BROKERS,
                group_id=KAFKA_CONSUMER_GROUP,
                enable_auto_commit=False,
                auto_offset_reset="earliest",
            )
            self._producer = AIOKafkaProducer(bootstrap_servers=KAFKA_BROKERS)
            # A broker can answer health probes before its group coordinator is ready. Bound
            # startup so an unavailable coordinator cannot hold the HTTP service in lifespan.
            await asyncio.wait_for(self._consumer.start(), timeout=_START_TIMEOUT_SECONDS)
            await asyncio.wait_for(self._producer.start(), timeout=_START_TIMEOUT_SECONDS)
        except Exception:  # noqa: BLE001 -- indexing must never block the rest of the service.
            logger.exception("Kafka consumer failed to start; continuing without RAG indexing.")
            for client in (self._producer, self._consumer):
                if client is not None:
                    try:
                        await asyncio.wait_for(client.stop(), timeout=5)
                    except Exception:  # noqa: BLE001 -- best-effort cleanup on startup failure.
                        logger.exception("Kafka client cleanup failed after startup error.")
            self._consumer = None
            self._producer = None
            return
        self._task = asyncio.create_task(self._run())

    async def stop(self) -> None:
        if self._task is not None:
            self._task.cancel()
            try:
                await self._task
            except asyncio.CancelledError:
                pass
        if self._consumer is not None:
            await self._consumer.stop()
        if self._producer is not None:
            await self._producer.stop()

    async def _run(self) -> None:
        assert self._consumer is not None
        logger.info("Knowledge event consumer loop starting.")
        try:
            async for message in self._consumer:
                logger.info("Received raw knowledge event at offset %s partition %s.",
                            message.offset, message.partition)
                try:
                    await self.handle_raw(message.value, commit=True)
                except Exception:  # noqa: BLE001 -- one bad message must never kill the loop.
                    logger.exception("Unhandled error processing a knowledge event; skipping.")
        except asyncio.CancelledError:
            raise
        except Exception:  # noqa: BLE001 -- surface any consumer-loop-ending failure loudly.
            logger.exception("Knowledge event consumer loop exited unexpectedly.")

    async def handle_raw(self, raw_value: bytes, *, commit: bool) -> None:
        try:
            envelope = json.loads(raw_value.decode("utf-8"))
        except Exception:  # noqa: BLE001
            logger.exception("Malformed knowledge event envelope; routing to DLT.")
            await self._to_dlt(raw_value, "MALFORMED_ENVELOPE")
            if commit:
                await self._consumer.commit()
            return
        await self.handle_envelope(envelope, raw_value, commit=commit)

    async def handle_envelope(self, envelope: dict, raw_value: bytes, *, commit: bool) -> None:
        event_id = envelope.get("eventId")
        event_type = envelope.get("eventType")
        aggregate_id = envelope.get("aggregateId")
        producer_name = envelope.get("producer")
        payload = envelope.get("payload") or {}

        if producer_name != "knowledge-service":
            logger.warning("Ignoring knowledge event from unexpected producer %r.", producer_name)
            await self._to_dlt(raw_value, "UNEXPECTED_PRODUCER")
            if commit:
                await self._consumer.commit()
            return

        if event_type not in _HANDLERS:
            # A future, not-yet-handled event type is not an error -- only ConceptPublished/
            # ResourcePublished are this service's concern today.
            if commit:
                await self._consumer.commit()
            return

        if await self._already_processed(event_id):
            if commit:
                await self._consumer.commit()
            return

        for attempt in range(1, _MAX_ATTEMPTS + 1):
            try:
                count = await _HANDLERS[event_type](payload)
                logger.info("Indexed %s chunk(s) for %s (eventId=%s).", count, event_type, event_id)
                await self._mark_processed(event_id, event_type, aggregate_id)
                if commit:
                    await self._consumer.commit()
                return
            except Exception:  # noqa: BLE001
                logger.exception("Attempt %s/%s failed indexing %s (eventId=%s).",
                                  attempt, _MAX_ATTEMPTS, event_type, event_id)
                if attempt < _MAX_ATTEMPTS:
                    await asyncio.sleep(_RETRY_DELAY_SECONDS)
        await self._to_dlt(raw_value, "INDEXING_FAILED")
        if commit:
            await self._consumer.commit()

    async def _already_processed(self, event_id: str | None) -> bool:
        if event_id is None:
            return False
        pool = await db.pool()
        async with pool.connection() as conn, conn.cursor() as cur:
            await cur.execute("SELECT 1 FROM processed_events WHERE event_id = %s", (event_id,))
            return (await cur.fetchone()) is not None

    async def _mark_processed(self, event_id: str, event_type: str, aggregate_id: str) -> None:
        pool = await db.pool()
        async with pool.connection() as conn:
            await conn.execute(
                """
                INSERT INTO processed_events (event_id, event_type, aggregate_id)
                VALUES (%s, %s, %s) ON CONFLICT (event_id) DO NOTHING
                """,
                (event_id, event_type, aggregate_id),
            )

    async def _to_dlt(self, raw_value: bytes, reason: str) -> None:
        if self._producer is None:
            logger.error("No DLT producer available; event dropped after failure (%s).", reason)
            return
        try:
            await self._producer.send_and_wait(
                KNOWLEDGE_EVENTS_DLT_TOPIC, raw_value, headers=[("failureReason", reason.encode())]
            )
        except Exception:  # noqa: BLE001
            logger.exception("Failed to publish to the DLT; event dropped (%s).", reason)
