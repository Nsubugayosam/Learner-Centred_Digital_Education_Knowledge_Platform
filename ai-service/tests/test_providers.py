import json
from types import SimpleNamespace
from unittest.mock import AsyncMock

import httpx
import pytest

from app import config, providers
from app.providers.gemini_provider import GeminiProvider, GeminiUnavailable
from app.providers.ollama_provider import OllamaProvider, OllamaUnavailable
from app.providers.openai_provider import OpenAIProvider
from tests.fakes import FakeProvider

SECRET = "AIza-test-secret-key-never-logged"


def _fake_chat_response(text: str):
    return SimpleNamespace(choices=[SimpleNamespace(message=SimpleNamespace(content=text))])


def _fake_embedding_response(vectors: list[list[float]]):
    return SimpleNamespace(data=[SimpleNamespace(embedding=v) for v in vectors])


# ---- OpenAI (unchanged behaviour) ---------------------------------------------------------

@pytest.mark.asyncio
async def test_openai_generate_returns_provider_neutral_result():
    provider = OpenAIProvider(api_key="test-key", chat_model="gpt-test")
    provider._client.chat.completions.create = AsyncMock(
        return_value=_fake_chat_response("Osmosis moves water across a membrane."))
    result = await provider.generate("system", "user question")
    assert result.text == "Osmosis moves water across a membrane."
    assert result.model == "gpt-test"
    assert "response_format" not in provider._client.chat.completions.create.call_args.kwargs


@pytest.mark.asyncio
async def test_openai_json_output_requests_a_json_object():
    provider = OpenAIProvider(api_key="test-key", chat_model="gpt-test")
    provider._client.chat.completions.create = AsyncMock(return_value=_fake_chat_response("{}"))
    await provider.generate("system", "user", json_output=True)
    assert provider._client.chat.completions.create.call_args.kwargs["response_format"] == {
        "type": "json_object"}


@pytest.mark.asyncio
async def test_openai_embed_returns_plain_float_lists():
    provider = OpenAIProvider(api_key="test-key", embedding_model="embed-test")
    provider._client.embeddings.create = AsyncMock(
        return_value=_fake_embedding_response([[0.1, 0.2], [0.3, 0.4]]))
    assert await provider.embed(["first", "second"]) == [[0.1, 0.2], [0.3, 0.4]]
    assert provider.embedding_model == "embed-test"


# ---- Factory -----------------------------------------------------------------------------

@pytest.fixture
def fresh_factory(monkeypatch):
    providers.reset_for_tests()
    yield monkeypatch
    providers.reset_for_tests()


def test_factory_none_means_degraded_mode(fresh_factory):
    fresh_factory.setattr(config, "AI_PROVIDER", "none")
    assert providers.default_provider() is None


def test_factory_builds_gemini_only_with_a_key(fresh_factory):
    fresh_factory.setattr(config, "AI_PROVIDER", "gemini")
    fresh_factory.setattr(config, "GEMINI_API_KEY", None)
    assert providers.default_provider() is None
    providers.reset_for_tests()
    fresh_factory.setattr(config, "GEMINI_API_KEY", SECRET)
    provider = providers.default_provider()
    assert isinstance(provider, GeminiProvider) and provider.name == "gemini"
    assert providers.default_provider() is provider  # one shared client per process


def test_factory_builds_ollama_without_any_key(fresh_factory):
    fresh_factory.setattr(config, "AI_PROVIDER", "ollama")
    provider = providers.default_provider()
    assert isinstance(provider, OllamaProvider)
    assert provider.embedding_model == config.OLLAMA_EMBEDDING_MODEL


def test_factory_builds_openai_only_with_a_key(fresh_factory):
    fresh_factory.setattr(config, "AI_PROVIDER", "openai")
    fresh_factory.setattr(config, "OPENAI_API_KEY", None)
    assert providers.default_provider() is None
    providers.reset_for_tests()
    fresh_factory.setattr(config, "OPENAI_API_KEY", "sk-configured")
    assert isinstance(providers.default_provider(), OpenAIProvider)


# ---- Gemini (mocked HTTP) -------------------------------------------------------------------

def _gemini(handler, **overrides):
    settings = dict(embedding_dimensions=768, max_output_tokens=256, temperature=0.3,
                    thinking_level="minimal", timeout_seconds=5, retry_max_wait_seconds=0)
    settings.update(overrides)
    return GeminiProvider(SECRET, "https://gemini.test/v1beta", "gemini-test", "embed-test",
                          transport=httpx.MockTransport(handler), **settings)


@pytest.mark.asyncio
async def test_gemini_generate_sends_key_only_as_a_header_and_parses_the_answer():
    seen = {}

    def handler(request: httpx.Request) -> httpx.Response:
        seen["url"] = str(request.url)
        seen["key"] = request.headers.get("x-goog-api-key")
        seen["body"] = json.loads(request.content)
        return httpx.Response(200, json={"candidates": [{"content": {"parts": [
            {"text": "thinking", "thought": True}, {"text": "Water moves across."}]}}],
            "usageMetadata": {"promptTokenCount": 10, "candidatesTokenCount": 4}})

    result = await _gemini(handler).generate("sys", "question")
    assert result.text == "Water moves across."  # thought parts never reach the learner
    assert seen["key"] == SECRET and SECRET not in seen["url"]
    assert seen["url"].endswith("/models/gemini-test:generateContent")
    assert seen["body"]["systemInstruction"]["parts"][0]["text"] == "sys"
    assert seen["body"]["generationConfig"]["thinkingConfig"] == {"thinkingLevel": "minimal"}
    assert "responseMimeType" not in seen["body"]["generationConfig"]


@pytest.mark.asyncio
async def test_gemini_json_output_sets_the_json_mime_type():
    bodies = []

    def handler(request):
        bodies.append(json.loads(request.content))
        return httpx.Response(200, json={"candidates": [{"content": {"parts": [{"text": "{}"}]}}]})

    await _gemini(handler).generate("sys", "q", json_output=True)
    assert bodies[0]["generationConfig"]["responseMimeType"] == "application/json"


@pytest.mark.asyncio
async def test_gemini_embed_uses_task_types_dimensions_and_batches():
    bodies = []

    def handler(request):
        body = json.loads(request.content)
        bodies.append(body)
        return httpx.Response(200, json={"embeddings": [{"values": [0.5, 0.5]}
                                                        for _ in body["requests"]]})

    provider = _gemini(handler)
    documents = await provider.embed([f"t{i}" for i in range(150)])
    query = await provider.embed(["why?"], purpose="query")
    assert len(documents) == 150 and query == [[0.5, 0.5]]
    assert [len(body["requests"]) for body in bodies] == [100, 50, 1]
    assert bodies[0]["requests"][0]["taskType"] == "RETRIEVAL_DOCUMENT"
    assert bodies[0]["requests"][0]["outputDimensionality"] == 768
    assert bodies[2]["requests"][0]["taskType"] == "RETRIEVAL_QUERY"
    assert provider.embedding_model == "embed-test@768"


@pytest.mark.asyncio
async def test_gemini_thinking_budget_is_used_only_when_no_level_is_set():
    bodies = []

    def handler(request):
        bodies.append(json.loads(request.content))
        return httpx.Response(200, json={"candidates": [{"content": {"parts": [{"text": "ok"}]}}]})

    await _gemini(handler, thinking_level=None, thinking_budget=0).generate("s", "q")
    await _gemini(handler, thinking_level=None, thinking_budget=None).generate("s", "q")
    assert bodies[0]["generationConfig"]["thinkingConfig"] == {"thinkingBudget": 0}
    assert "thinkingConfig" not in bodies[1]["generationConfig"]


def _error(status, reason=None, quota_id=None, retry_delay=None, message="detail"):
    details = []
    if reason:
        details.append({"@type": "type.googleapis.com/google.rpc.ErrorInfo", "reason": reason})
    if quota_id:
        details.append({"@type": "type.googleapis.com/google.rpc.QuotaFailure",
                        "violations": [{"quotaId": quota_id}]})
    if retry_delay:
        details.append({"@type": "type.googleapis.com/google.rpc.RetryInfo",
                        "retryDelay": retry_delay})
    return httpx.Response(status, json={"error": {"code": status, "message": message,
                                                  "details": details}})


@pytest.mark.asyncio
@pytest.mark.parametrize("response,kind", [
    (_error(400, reason="API_KEY_INVALID"), "invalid_credentials"),
    (_error(403), "invalid_credentials"),
    (_error(404), "model_unavailable"),
    (_error(429, quota_id="GenerateRequestsPerDayPerProjectPerModel-FreeTier"), "quota_exhausted"),
    (_error(429, quota_id="GenerateRequestsPerMinutePerProjectPerModel-FreeTier",
            retry_delay="30s"), "rate_limited"),
    (_error(400), "bad_request"),
])
async def test_gemini_errors_are_classified_and_not_retried_when_futile(response, kind):
    calls = []

    def handler(request):
        calls.append(1)
        return response

    with pytest.raises(GeminiUnavailable) as error:
        await _gemini(handler, retry_max_wait_seconds=3).generate("sys", "q")
    assert error.value.kind == kind
    assert len(calls) == 1  # invalid key, missing model, daily quota or a long wait: no retry


@pytest.mark.asyncio
async def test_gemini_retries_once_on_a_short_rate_limit_then_succeeds():
    responses = [_error(429, quota_id="PerMinute", retry_delay="0s"),
                 httpx.Response(200, json={"candidates": [{"content": {"parts": [{"text": "ok"}]}}]})]
    result = await _gemini(lambda request: responses.pop(0), retry_max_wait_seconds=3).generate(
        "s", "q")
    assert result.text == "ok" and responses == []


@pytest.mark.asyncio
async def test_gemini_retries_overload_only_once():
    calls = []

    def handler(request):
        calls.append(1)
        return _error(503, retry_delay="0s")

    with pytest.raises(GeminiUnavailable) as error:
        await _gemini(handler, retry_max_wait_seconds=3).generate("s", "q")
    assert error.value.kind == "provider_unavailable" and len(calls) == 2


@pytest.mark.asyncio
async def test_gemini_health_names_the_problem_without_secrets():
    health = await _gemini(lambda request: _error(400, reason="API_KEY_INVALID")).health()
    assert health == {"reachable": False, "problem": "invalid_credentials"}


@pytest.mark.asyncio
@pytest.mark.parametrize("response", [
    httpx.Response(429, text=f"quota for {SECRET}"),
    httpx.Response(200, json={"candidates": []}),
    httpx.Response(200, json={"candidates": [{"content": {"parts": [{"text": "  "}]}}]}),
])
async def test_gemini_failures_raise_without_leaking_key_or_body(response):
    with pytest.raises(GeminiUnavailable) as error:
        await _gemini(lambda request: response).generate("sys", "q")
    assert SECRET not in str(error.value)


@pytest.mark.asyncio
async def test_gemini_timeout_and_connection_errors_raise_unavailable():
    def timeout(request):
        raise httpx.ReadTimeout("slow", request=request)

    def refused(request):
        raise httpx.ConnectError("refused", request=request)

    for handler in (timeout, refused):
        with pytest.raises(GeminiUnavailable):
            await _gemini(handler).embed(["x"])


@pytest.mark.asyncio
async def test_gemini_health_never_raises():
    def refused(request):
        raise httpx.ConnectError("refused", request=request)

    assert await _gemini(refused).health() == {"reachable": False, "problem": "network"}
    ok = await _gemini(lambda request: httpx.Response(200, json={})).health()
    assert ok["reachable"] is True


# ---- Ollama (mocked HTTP) -------------------------------------------------------------------

def _ollama(handler):
    return OllamaProvider("http://ollama.test:11434", "qwen-test", "embed-test", num_ctx=2048,
                          num_predict=128, temperature=0.2, keep_alive="5m", timeout_seconds=5,
                          embed_timeout_seconds=5, query_prefix="q: ", document_prefix="d: ",
                          transport=httpx.MockTransport(handler))


@pytest.mark.asyncio
async def test_ollama_generate_disables_thinking_bounds_resources_and_strips_think_blocks():
    seen = {}

    def handler(request):
        seen["path"] = request.url.path
        seen["body"] = json.loads(request.content)
        return httpx.Response(200, json={"message": {"content": "<think>hidden</think>Answer."},
                                         "prompt_eval_count": 50, "eval_count": 5})

    result = await _ollama(handler).generate("sys", "q")
    assert result.text == "Answer."
    assert seen["path"] == "/api/chat"
    body = seen["body"]
    assert body["think"] is False and body["stream"] is False and body["keep_alive"] == "5m"
    assert body["options"] == {"num_ctx": 2048, "num_predict": 128, "temperature": 0.2}
    assert "format" not in body


@pytest.mark.asyncio
async def test_ollama_json_output_and_embedding_prefixes():
    bodies = []

    def handler(request):
        body = json.loads(request.content)
        bodies.append((request.url.path, body))
        if request.url.path == "/api/embed":
            return httpx.Response(200, json={"embeddings": [[0.1] for _ in body["input"]]})
        return httpx.Response(200, json={"message": {"content": "{}"}})

    provider = _ollama(handler)
    await provider.generate("sys", "q", json_output=True)
    await provider.embed(["doc one"])
    await provider.embed(["why?"], purpose="query")
    assert bodies[0][1]["format"] == "json"
    assert bodies[1][1]["input"] == ["d: doc one"]
    assert bodies[2][1]["input"] == ["q: why?"]


@pytest.mark.asyncio
async def test_ollama_unavailable_missing_model_and_bad_shapes_raise():
    def refused(request):
        raise httpx.ConnectError("refused", request=request)

    with pytest.raises(OllamaUnavailable):
        await _ollama(refused).generate("sys", "q")
    with pytest.raises(OllamaUnavailable) as missing:
        await _ollama(lambda r: httpx.Response(404, json={"error": "model not found"})).generate(
            "s", "q")
    assert "404" in str(missing.value)
    with pytest.raises(OllamaUnavailable):
        await _ollama(lambda r: httpx.Response(200, json={"embeddings": []})).embed(["a"])


@pytest.mark.asyncio
async def test_ollama_health_reports_missing_models():
    def handler(request):
        return httpx.Response(200, json={"models": [{"name": "qwen-test"}]})

    assert await _ollama(handler).health() == {"reachable": True, "missingModels": ["embed-test"]}


# ---- Opt-in fallback ------------------------------------------------------------------------

class _Failing(FakeProvider):
    name = "primary"

    async def generate(self, system_prompt, user_prompt, *, json_output=False,
                       max_output_tokens=None):
        raise RuntimeError("primary down")


class _Cloud(FakeProvider):
    name = "cloud"
    embedding_model = "cloud-embeddings"


def _with_builders(monkeypatch, primary, fallback, fallback_name="gemini", authorized=False):
    providers.reset_for_tests()
    monkeypatch.setattr(config, "AI_PROVIDER", "ollama")
    monkeypatch.setattr(config, "AI_FALLBACK_PROVIDER", fallback_name)
    monkeypatch.setattr(config, "AI_FALLBACK_CLOUD_AUTHORIZED", authorized)
    monkeypatch.setattr(providers, "_build",
                        lambda choice: primary if choice == "ollama" else fallback)


def test_no_fallback_is_configured_by_default():
    assert config.AI_FALLBACK_PROVIDER is None
    assert config.AI_FALLBACK_CLOUD_AUTHORIZED is False


@pytest.mark.asyncio
async def test_cloud_fallback_is_never_used_without_authorisation(monkeypatch):
    primary = _Failing()
    _with_builders(monkeypatch, primary, _Cloud(), authorized=False)
    assert providers.default_provider() is primary
    with pytest.raises(RuntimeError):
        await providers.default_provider().generate("s", "q")
    providers.reset_for_tests()


@pytest.mark.asyncio
async def test_authorised_fallback_covers_generation_but_never_embeddings(monkeypatch):
    primary, cloud = _Failing(), _Cloud(generated_text="from the cloud")
    _with_builders(monkeypatch, primary, cloud, authorized=True)
    provider = providers.default_provider()
    assert isinstance(provider, providers.GenerationFallback)
    assert (await provider.generate("s", "q")).text == "from the cloud"
    await provider.embed(["text"], purpose="query")
    assert primary.embed_calls == [["text"]] and cloud.embed_calls == []
    assert provider.embedding_model == primary.embedding_model
    providers.reset_for_tests()


@pytest.mark.asyncio
async def test_a_per_call_cap_overrides_the_default_answer_length():
    bodies = []

    def ollama_handler(request):
        bodies.append(json.loads(request.content))
        return httpx.Response(200, json={"message": {"content": "ok"}})

    def gemini_handler(request):
        bodies.append(json.loads(request.content))
        return httpx.Response(200, json={"candidates": [{"content": {"parts": [{"text": "ok"}]}}]})

    ollama = _ollama(ollama_handler)
    await ollama.generate("s", "q", max_output_tokens=100)
    await ollama.generate("s", "q")
    await _gemini(gemini_handler).generate("s", "q", max_output_tokens=100)
    assert bodies[0]["options"]["num_predict"] == 100
    assert bodies[1]["options"]["num_predict"] == 128  # the configured default is untouched
    assert bodies[2]["generationConfig"]["maxOutputTokens"] == 100
