"""ai-service: non-authoritative AI assistance (AGENTS.md §17). See
docs/project-management/02-phase-notes/phase-05-ai-rag.md for current scope and boundaries."""
import asyncio
import logging
import uuid
from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI, HTTPException
from opentelemetry.instrumentation.fastapi import FastAPIInstrumentor
from pydantic import BaseModel, Field

from app import db, eureka, indexing, telemetry
from app.experiment import explain_experiment as run_explain_experiment
from app.explain import explain as run_explain
from app.analysis import analyse as run_analysis
from app.guided import guide as run_guided
from app.hint import HintInteractionMismatch, HintInteractionNotFound, hint as run_hint
from app.kafka_consumer import KnowledgeEventConsumer
from app.practice import generate as run_practice
from app.providers import default_provider
from app.security import Identity, current_identity, require_authority

# Never configured anywhere else (uvicorn's own access-log config is separate from the
# application's own logger hierarchy) -- without this, every logger.info/.exception call in
# this codebase is silently dropped (the root logger's default level is WARNING).
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)
_consumer = KnowledgeEventConsumer()


@asynccontextmanager
async def lifespan(_: FastAPI):
    telemetry.configure()
    await eureka.register()
    try:
        await db.run_migrations()
    except Exception:  # noqa: BLE001 -- indexing/retrieval degrade; core service must still start.
        logger.exception("ai_schema migrations failed; indexing/retrieval will be unavailable.")
    await _consumer.start()
    # Embed anything not yet embedded by the active provider, without delaying startup.
    embedding = asyncio.create_task(_embed_pending_safely())
    try:
        yield
    finally:
        embedding.cancel()
        await _consumer.stop()
        await db.close_pool()
        await eureka.deregister()


async def _embed_pending_safely() -> None:
    try:
        await indexing.embed_pending()
    except asyncio.CancelledError:
        raise
    except Exception:  # noqa: BLE001 -- retried on the next start or via the admin route.
        logger.exception("Background embedding of pending chunks failed.")


app = FastAPI(title="ai-service", lifespan=lifespan)
FastAPIInstrumentor.instrument_app(app)


@app.get("/actuator/health")
def health() -> dict:
    return {"status": "UP"}


@app.get("/api/v1/ai/status")
async def status(identity: Identity = Depends(current_identity)) -> dict:
    """Authenticated diagnostic: which provider and models are active and whether the provider
    answers. Never reports a key or endpoint credentials (ADR 0004/0006)."""
    provider = default_provider()
    body = {"userId": identity.user_id, "generationConfigured": provider is not None,
            "provider": provider.name if provider else "none"}
    if provider is not None:
        body["embeddingModel"] = provider.embedding_model
        body.update(await provider.health())
    return body


class ExplainRequest(BaseModel):
    question: str
    mode: str = "EXPLAIN"
    conceptId: str | None = None
    resourceId: str | None = None


@app.post("/api/v1/ai/explain")
async def explain_route(request: ExplainRequest,
                         identity: Identity = Depends(current_identity)) -> dict:
    result = await run_explain(default_provider(), request.question, mode=request.mode,
                                concept_id=request.conceptId, resource_id=request.resourceId)
    return {
        "interactionId": result.interaction_id,
        "mode": result.mode,
        "response": result.response,
        "groundingStatus": result.grounding_status,
        "sources": result.sources,
    }


class ExplainExperimentRequest(BaseModel):
    """`laboratory-service` is the only caller (ADR 0008): it owns what context is safe to send."""
    question: str = Field(min_length=1, max_length=1000)
    context: dict = Field(default_factory=dict)


@app.post("/api/v1/ai/explain-experiment")
async def explain_experiment_route(request: ExplainExperimentRequest,
                                    identity: Identity = Depends(current_identity)) -> dict:
    result = await run_explain_experiment(default_provider(), request.question, request.context)
    return {
        "interactionId": result.interaction_id,
        "response": result.response,
        "groundingStatus": result.grounding_status,
    }


class HintRequest(BaseModel):
    question: str
    conceptId: str | None = None
    resourceId: str | None = None
    attemptId: str | None = None
    questionId: str | None = None
    interactionId: str | None = None


@app.post("/api/v1/ai/hint")
async def hint_route(request: HintRequest, identity: Identity = Depends(current_identity)) -> dict:
    """Omit interactionId to start hinting a new question; echo the returned one to advance it."""
    if request.interactionId is not None:
        try:
            uuid.UUID(request.interactionId)
        except ValueError:
            raise HTTPException(status_code=404, detail="Hint interaction not found.")
    try:
        result = await run_hint(
            default_provider(), identity.user_id, request.question,
            concept_id=request.conceptId, resource_id=request.resourceId,
            attempt_id=request.attemptId, question_id=request.questionId,
            interaction_id=request.interactionId)
    except HintInteractionNotFound:
        raise HTTPException(status_code=404, detail="Hint interaction not found.")
    except HintInteractionMismatch:
        raise HTTPException(status_code=409, detail="Hint interaction does not match this question or context.")
    return {
        "interactionId": result.interaction_id,
        "hintLevel": result.hint_level,
        "maxHintLevel": result.max_hint_level,
        "status": result.status,
        "response": result.response,
        "groundingStatus": result.grounding_status,
        "sources": result.sources,
    }


class GeneratePracticeRequest(BaseModel):
    conceptId: str
    count: int = Field(default=3, ge=1, le=5)
    type: str | None = None


@app.post("/api/v1/ai/generate-practice")
async def generate_practice_route(request: GeneratePracticeRequest,
                                   identity: Identity = Depends(current_identity)) -> dict:
    """Temporary AI-generated draft practice: no answer key, not stored, not official, never
    promoted to the Assessment question bank (that needs human review -- architecture §54-55)."""
    result = await run_practice(default_provider(), concept_id=request.conceptId,
                                 count=request.count, item_type=request.type)
    return {
        "generationId": result.generation_id,
        "origin": "AI_GENERATED_DRAFT",
        "items": result.items,
        "message": result.message,
        "groundingStatus": result.grounding_status,
        "sources": result.sources,
    }


class GuidedReasoningRequest(BaseModel):
    question: str = Field(min_length=1, max_length=2000)
    attempt: str | None = Field(default=None, max_length=4000)
    conceptId: str | None = None
    resourceId: str | None = None


@app.post("/api/v1/ai/guided-reasoning")
async def guided_reasoning_route(request: GuidedReasoningRequest,
                                  identity: Identity = Depends(current_identity)) -> dict:
    """One guiding step per call; the client re-sends the learner's latest attempt. Stateless."""
    result = await run_guided(default_provider(), request.question, attempt=request.attempt,
                               concept_id=request.conceptId, resource_id=request.resourceId)
    return {
        "interactionId": result.interaction_id,
        "response": result.response,
        "groundingStatus": result.grounding_status,
        "sources": result.sources,
    }


class AnalyseExplanationRequest(BaseModel):
    conceptId: str
    explanation: str = Field(min_length=1, max_length=4000)


@app.post("/api/v1/ai/analyse-explanation")
async def analyse_explanation_route(request: AnalyseExplanationRequest,
                                     identity: Identity = Depends(current_identity)) -> dict:
    """Feedback on the learner's own explanation -- potential evidence only, never a mastery
    decision. The learner's text is echoed back separately and is not stored."""
    result = await run_analysis(default_provider(), request.explanation, concept_id=request.conceptId)
    return {
        "interactionId": result.interaction_id,
        "learnerResponse": result.learner_response,
        "analysis": result.analysis,
        "message": result.message,
        "groundingStatus": result.grounding_status,
        "sources": result.sources,
    }


class ReindexRequest(BaseModel):
    conceptId: str | None = None
    resourceId: str | None = None
    version: int = 1


@app.post("/api/v1/ai/admin/embed-pending")
async def embed_pending_route(_: Identity = Depends(require_authority("AI:REINDEX"))) -> dict:
    """Recovery: embed chunks missing an embedding from the active model (e.g. after a switch)."""
    return {"embedded": await indexing.embed_pending()}


@app.post("/api/v1/ai/admin/reindex")
async def reindex_route(request: ReindexRequest,
                         _: Identity = Depends(require_authority("AI:REINDEX"))) -> dict:
    """Explicit recovery/admin capability -- never the normal indexing path, which is always the
    Kafka consumer reacting to a genuine publish event. Useful for rebuilding the index after a
    chunking-logic change or recovering from a dropped/DLT'd event, never for routine updates."""
    if request.conceptId:
        count = await indexing.index_concept({"conceptId": request.conceptId,
                                               "version": request.version})
    elif request.resourceId:
        count = await indexing.index_resource({"resourceId": request.resourceId,
                                                "version": request.version})
    else:
        return {"indexed": 0, "error": "conceptId or resourceId is required"}
    return {"indexed": count}
