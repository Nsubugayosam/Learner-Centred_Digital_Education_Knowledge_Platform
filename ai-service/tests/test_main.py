import uuid

import jwt
import pytest
from fastapi.testclient import TestClient

from app import main
from app.config import JWT_SECRET
from app.explain import ExplainResult
from app.main import app


EXISTING = str(uuid.uuid4())


def _token(authorities=None, user_id="learner-1") -> str:
    return jwt.encode({"userId": user_id, "authorities": authorities or [], "roles": []},
                       JWT_SECRET, algorithm="HS512")


@pytest.fixture(autouse=True)
def no_real_infrastructure(monkeypatch):
    """main.py's lifespan now also runs ai_schema migrations and starts the Kafka consumer --
    both already degrade gracefully without real infrastructure (see their own try/except), but
    route-wiring tests here should stay fast and independent of any real DB/Kafka regardless."""
    async def noop():
        return None
    monkeypatch.setattr(main.db, "run_migrations", noop)
    monkeypatch.setattr(main._consumer, "start", noop)
    monkeypatch.setattr(main._consumer, "stop", noop)


def test_health_is_public():
    with TestClient(app) as client:
        response = client.get("/actuator/health")
    assert response.status_code == 200
    assert response.json() == {"status": "UP"}


def test_status_requires_authentication():
    with TestClient(app) as client:
        response = client.get("/api/v1/ai/status")
    assert response.status_code == 401  # auto_error=False -> current_identity's own 401, not
    # FastAPI's default HTTPBearer 403, so the error body is consistent with every other route.


def test_status_reports_generation_not_configured_without_leaking_a_key():
    with TestClient(app) as client:
        response = client.get("/api/v1/ai/status", headers={"Authorization": f"Bearer {_token()}"})
    assert response.status_code == 200
    body = response.json()
    assert body["userId"] == "learner-1"
    assert body["generationConfigured"] is False
    assert body["provider"] == "none"
    assert "API_KEY" not in response.text


def test_explain_requires_authentication():
    with TestClient(app) as client:
        response = client.post("/api/v1/ai/explain", json={"question": "Why?"})
    assert response.status_code == 401


def test_explain_route_returns_the_result_shape(monkeypatch):
    async def fake_explain(provider, question, *, mode="EXPLAIN", concept_id=None, resource_id=None):
        assert question == "Why does ice float?"
        assert mode == "SIMPLIFY"
        assert concept_id == "concept-1"
        return ExplainResult("interaction-1", mode, "Because it is less dense.",
                              "GROUNDED", [{"sourceType": "CONCEPT", "sourceId": "concept-1",
                                            "title": "Density"}])
    monkeypatch.setattr(main, "run_explain", fake_explain)

    with TestClient(app) as client:
        response = client.post("/api/v1/ai/explain",
                                json={"question": "Why does ice float?", "mode": "SIMPLIFY",
                                      "conceptId": "concept-1"},
                                headers={"Authorization": f"Bearer {_token()}"})

    assert response.status_code == 200
    assert response.json() == {
        "interactionId": "interaction-1", "mode": "SIMPLIFY",
        "response": "Because it is less dense.", "groundingStatus": "GROUNDED",
        "sources": [{"sourceType": "CONCEPT", "sourceId": "concept-1", "title": "Density"}],
    }


def test_hint_requires_authentication():
    with TestClient(app) as client:
        response = client.post("/api/v1/ai/hint", json={"question": "Why?"})
    assert response.status_code == 401


def test_hint_route_returns_the_result_shape(monkeypatch):
    from app.hint import HintResult

    async def fake_hint(provider, learner_id, question, *, concept_id=None, resource_id=None,
                         attempt_id=None, question_id=None, interaction_id=None):
        assert learner_id == "learner-1"
        assert question == "How do I start?"
        assert interaction_id == EXISTING
        return HintResult(EXISTING, 2, 3, "ACTIVE", "A nudge.", "GROUNDED", [])
    monkeypatch.setattr(main, "run_hint", fake_hint)

    with TestClient(app) as client:
        response = client.post("/api/v1/ai/hint",
                                json={"question": "How do I start?",
                                      "interactionId": EXISTING},
                                headers={"Authorization": f"Bearer {_token()}"})

    assert response.status_code == 200
    assert response.json() == {
        "interactionId": EXISTING, "hintLevel": 2, "maxHintLevel": 3,
        "status": "ACTIVE", "response": "A nudge.", "groundingStatus": "GROUNDED", "sources": [],
    }


def test_hint_route_returns_404_for_an_unknown_interaction(monkeypatch):
    from app.hint import HintInteractionNotFound

    async def fake_hint(*args, **kwargs):
        raise HintInteractionNotFound("missing")
    monkeypatch.setattr(main, "run_hint", fake_hint)

    with TestClient(app) as client:
        response = client.post("/api/v1/ai/hint",
                                json={"question": "Why?", "interactionId": str(uuid.uuid4())},
                                headers={"Authorization": f"Bearer {_token()}"})
    assert response.status_code == 404


def test_hint_route_rejects_a_mismatched_interaction(monkeypatch):
    from app.hint import HintInteractionMismatch

    async def fake_hint(*args, **kwargs):
        raise HintInteractionMismatch("wrong question")
    monkeypatch.setattr(main, "run_hint", fake_hint)

    with TestClient(app) as client:
        response = client.post("/api/v1/ai/hint",
                               json={"question": "Why?", "interactionId": str(uuid.uuid4())},
                               headers={"Authorization": f"Bearer {_token()}"})
    assert response.status_code == 409


def test_hint_route_returns_404_for_a_malformed_interaction_id():
    with TestClient(app) as client:
        response = client.post("/api/v1/ai/hint",
                                json={"question": "Why?", "interactionId": "not-a-uuid"},
                                headers={"Authorization": f"Bearer {_token()}"})
    assert response.status_code == 404


def test_generate_practice_route(monkeypatch):
    from app.practice import PracticeResult
    items = [{"type": "SHORT_ANSWER", "prompt": "Why?"}]

    async def fake_generate(provider, *, concept_id, count, item_type):
        assert (concept_id, count, item_type) == ("c-1", 2, "SHORT_ANSWER")
        return PracticeResult("p-1", items, None, "GROUNDED", [])
    monkeypatch.setattr(main, "run_practice", fake_generate)

    with TestClient(app) as client:
        body = {"conceptId": "c-1", "count": 2, "type": "SHORT_ANSWER"}
        assert client.post("/api/v1/ai/generate-practice", json=body).status_code == 401
        headers = {"Authorization": f"Bearer {_token()}"}
        response = client.post("/api/v1/ai/generate-practice", json=body, headers=headers)
        assert response.status_code == 200
        assert response.json() == {"generationId": "p-1", "origin": "AI_GENERATED_DRAFT",
                                   "items": items, "message": None,
                                   "groundingStatus": "GROUNDED", "sources": []}
        for bad in ({"conceptId": "c", "count": 0}, {"conceptId": "c", "count": 6}, {"count": 2}):
            assert client.post("/api/v1/ai/generate-practice", json=bad,
                               headers=headers).status_code == 422


def test_guided_reasoning_route(monkeypatch):
    from app.guided import GuidedResult

    async def fake_guide(provider, question, *, attempt=None, concept_id=None, resource_id=None):
        assert (question, attempt, concept_id) == ("Q?", "my try", "c-1")
        return GuidedResult("g-1", "What next?", "GROUNDED", [])
    monkeypatch.setattr(main, "run_guided", fake_guide)

    with TestClient(app) as client:
        body = {"question": "Q?", "attempt": "my try", "conceptId": "c-1"}
        assert client.post("/api/v1/ai/guided-reasoning", json=body).status_code == 401
        headers = {"Authorization": f"Bearer {_token()}"}
        response = client.post("/api/v1/ai/guided-reasoning", json=body, headers=headers)
        assert response.status_code == 200
        assert response.json() == {"interactionId": "g-1", "response": "What next?",
                                   "groundingStatus": "GROUNDED", "sources": []}
        assert client.post("/api/v1/ai/guided-reasoning", headers=headers,
                           json={"question": ""}).status_code == 422


def test_analyse_explanation_requires_authentication_and_valid_input():
    with TestClient(app) as client:
        assert client.post("/api/v1/ai/analyse-explanation",
                            json={"conceptId": "c", "explanation": "x"}).status_code == 401
        headers = {"Authorization": f"Bearer {_token()}"}
        assert client.post("/api/v1/ai/analyse-explanation", headers=headers,
                            json={"conceptId": "c", "explanation": ""}).status_code == 422
        assert client.post("/api/v1/ai/analyse-explanation", headers=headers,
                            json={"conceptId": "c", "explanation": "x" * 4001}).status_code == 422
        assert client.post("/api/v1/ai/analyse-explanation", headers=headers,
                            json={"explanation": "x"}).status_code == 422


def test_analyse_explanation_route_returns_the_result_shape(monkeypatch):
    from app.analysis import AnalysisResult
    analysis = {"accurate": ["a"], "possibleIssues": [], "missing": ["m"]}

    async def fake_analyse(provider, explanation, *, concept_id):
        assert (explanation, concept_id) == ("my words", "concept-1")
        return AnalysisResult("i-1", explanation, analysis, None, "GROUNDED", [])
    monkeypatch.setattr(main, "run_analysis", fake_analyse)

    with TestClient(app) as client:
        response = client.post("/api/v1/ai/analyse-explanation",
                                json={"conceptId": "concept-1", "explanation": "my words"},
                                headers={"Authorization": f"Bearer {_token()}"})
    assert response.status_code == 200
    assert response.json() == {"interactionId": "i-1", "learnerResponse": "my words",
                               "analysis": analysis, "message": None,
                               "groundingStatus": "GROUNDED", "sources": []}


def test_reindex_requires_the_ai_reindex_authority():
    with TestClient(app) as client:
        response = client.post("/api/v1/ai/admin/reindex", json={"conceptId": "c-1"},
                                headers={"Authorization": f"Bearer {_token(authorities=[])}"})
    assert response.status_code == 403


def test_reindex_with_the_authority_invokes_indexing(monkeypatch):
    calls = []
    async def fake_index_concept(payload):
        calls.append(payload)
        return 2
    monkeypatch.setattr(main.indexing, "index_concept", fake_index_concept)

    with TestClient(app) as client:
        response = client.post(
            "/api/v1/ai/admin/reindex", json={"conceptId": "c-1"},
            headers={"Authorization": f"Bearer {_token(authorities=['AI:REINDEX'])}"})

    assert response.status_code == 200
    assert response.json() == {"indexed": 2}
    assert calls == [{"conceptId": "c-1", "version": 1}]


def test_reindex_requires_a_concept_or_resource_id():
    with TestClient(app) as client:
        response = client.post(
            "/api/v1/ai/admin/reindex", json={},
            headers={"Authorization": f"Bearer {_token(authorities=['AI:REINDEX'])}"})
    assert response.status_code == 200
    assert response.json()["indexed"] == 0
