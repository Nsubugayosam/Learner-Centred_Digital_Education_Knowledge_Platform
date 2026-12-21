import asyncio
import json
import uuid

import pytest

from app import db, kafka_consumer
from app.kafka_consumer import KnowledgeEventConsumer


@pytest.mark.asyncio
async def test_kafka_coordinator_stall_does_not_block_http_startup(monkeypatch):
    class StalledConsumer:
        stopped = False

        def __init__(self, *args, **kwargs):
            pass

        async def start(self):
            await asyncio.Event().wait()

        async def stop(self):
            self.stopped = True

    class Producer:
        stopped = False

        def __init__(self, *args, **kwargs):
            pass

        async def start(self):
            raise AssertionError("Producer should not start after consumer timeout")

        async def stop(self):
            self.stopped = True

    consumer_client = StalledConsumer()
    producer_client = Producer()
    monkeypatch.setattr(kafka_consumer, "AIOKafkaConsumer", lambda *args, **kwargs: consumer_client)
    monkeypatch.setattr(kafka_consumer, "AIOKafkaProducer", lambda *args, **kwargs: producer_client)
    monkeypatch.setattr(kafka_consumer, "_START_TIMEOUT_SECONDS", 0.01)

    consumer = KnowledgeEventConsumer()
    await asyncio.wait_for(consumer.start(), timeout=1)

    assert consumer._consumer is None and consumer._producer is None
    assert consumer_client.stopped and producer_client.stopped


def _envelope(event_type: str, *, producer: str = "knowledge-service", payload: dict | None = None,
              event_id: str | None = None) -> dict:
    return {
        "eventId": event_id or str(uuid.uuid4()),
        "eventType": event_type,
        "eventVersion": 1,
        "occurredAt": "2026-10-23T00:00:00Z",
        "producer": producer,
        "correlationId": str(uuid.uuid4()),
        "aggregateType": "Concept",
        "aggregateId": str(uuid.uuid4()),
        "payload": payload or {},
    }


async def _processed_count(event_id: str) -> int:
    pool = await db.pool()
    async with pool.connection() as conn, conn.cursor() as cur:
        await cur.execute("SELECT count(*) FROM processed_events WHERE event_id = %s", (event_id,))
        return (await cur.fetchone())[0]


@pytest.mark.asyncio
async def test_a_successfully_indexed_event_is_recorded_as_processed(ai_database, monkeypatch):
    calls = []
    async def fake_handler(payload):
        calls.append(payload)
        return 3
    monkeypatch.setitem(kafka_consumer._HANDLERS, "ConceptPublished", fake_handler)

    consumer = KnowledgeEventConsumer()
    envelope = _envelope("ConceptPublished", payload={"conceptId": "c-1"})
    await consumer.handle_envelope(envelope, json.dumps(envelope).encode(), commit=False)

    assert calls == [{"conceptId": "c-1"}]
    assert await _processed_count(envelope["eventId"]) == 1


@pytest.mark.asyncio
async def test_a_duplicate_delivery_of_the_same_event_id_is_not_reprocessed(ai_database, monkeypatch):
    calls = []
    async def fake_handler(payload):
        calls.append(payload)
        return 1
    monkeypatch.setitem(kafka_consumer._HANDLERS, "ConceptPublished", fake_handler)

    consumer = KnowledgeEventConsumer()
    envelope = _envelope("ConceptPublished", payload={"conceptId": "c-2"})
    raw = json.dumps(envelope).encode()
    await consumer.handle_envelope(envelope, raw, commit=False)
    await consumer.handle_envelope(envelope, raw, commit=False)
    await consumer.handle_envelope(envelope, raw, commit=False)

    assert len(calls) == 1  # the second and third deliveries are recognised duplicates
    assert await _processed_count(envelope["eventId"]) == 1


@pytest.mark.asyncio
async def test_events_from_an_unexpected_producer_are_never_handled(ai_database, monkeypatch):
    calls = []
    async def fake_handler(payload):
        calls.append(payload)
        return 1
    monkeypatch.setitem(kafka_consumer._HANDLERS, "ConceptPublished", fake_handler)

    consumer = KnowledgeEventConsumer()
    envelope = _envelope("ConceptPublished", producer="some-other-service")
    await consumer.handle_envelope(envelope, json.dumps(envelope).encode(), commit=False)

    assert calls == []


@pytest.mark.asyncio
async def test_an_unrecognised_event_type_is_ignored_without_error(ai_database):
    consumer = KnowledgeEventConsumer()
    envelope = _envelope("SomeFutureEventType")
    # Must not raise -- a future, not-yet-handled event type is expected, not an error.
    await consumer.handle_envelope(envelope, json.dumps(envelope).encode(), commit=False)


@pytest.mark.asyncio
async def test_a_malformed_envelope_is_routed_to_the_dlt_not_raised(ai_database):
    consumer = KnowledgeEventConsumer()
    # No real producer configured (self._producer is None) -- must log and return, never raise.
    await consumer.handle_raw(b"not valid json {{{", commit=False)


@pytest.mark.asyncio
async def test_a_handler_that_always_fails_is_retried_then_routed_to_the_dlt(ai_database, monkeypatch):
    attempts = []
    async def failing_handler(payload):
        attempts.append(payload)
        raise RuntimeError("simulated indexing failure")
    monkeypatch.setitem(kafka_consumer._HANDLERS, "ConceptPublished", failing_handler)
    monkeypatch.setattr(kafka_consumer, "_RETRY_DELAY_SECONDS", 0)

    consumer = KnowledgeEventConsumer()
    envelope = _envelope("ConceptPublished", payload={"conceptId": "c-3"})
    await consumer.handle_envelope(envelope, json.dumps(envelope).encode(), commit=False)

    assert len(attempts) == kafka_consumer._MAX_ATTEMPTS
    assert await _processed_count(envelope["eventId"]) == 0  # never marked processed


@pytest.mark.asyncio
async def test_a_handler_that_fails_then_succeeds_is_recorded_as_processed(ai_database, monkeypatch):
    attempts = []
    async def flaky_handler(payload):
        attempts.append(payload)
        if len(attempts) < 2:
            raise RuntimeError("transient failure")
        return 1
    monkeypatch.setitem(kafka_consumer._HANDLERS, "ConceptPublished", flaky_handler)
    monkeypatch.setattr(kafka_consumer, "_RETRY_DELAY_SECONDS", 0)

    consumer = KnowledgeEventConsumer()
    envelope = _envelope("ConceptPublished", payload={"conceptId": "c-4"})
    await consumer.handle_envelope(envelope, json.dumps(envelope).encode(), commit=False)

    assert len(attempts) == 2
    assert await _processed_count(envelope["eventId"]) == 1
