"""Google Gemini ModelProvider adapter (ADR 0006), over Gemini's official REST API so no extra SDK
is needed. Gemini-specific shapes never escape this module.

The API key travels only in the x-goog-api-key header (never in a URL, so it cannot leak through
access logs or error messages) and is never logged or echoed back. Error bodies are never
quoted either: only Google's machine-readable status and reason are read, to classify the error."""
import asyncio
import logging

import httpx

from app import config
from app.providers.base import GenerationResult, ModelProvider

logger = logging.getLogger(__name__)
_BATCH = 100  # batchEmbedContents accepts at most 100 requests per call.


class GeminiUnavailable(RuntimeError):
    """kind is one of: invalid_credentials, model_unavailable, quota_exhausted, rate_limited,
    provider_unavailable, timeout, network, blocked, bad_request, unexpected_response."""

    def __init__(self, kind: str, message: str) -> None:
        super().__init__(f"{kind}: {message}")
        self.kind = kind


class GeminiProvider(ModelProvider):
    name = "gemini"

    def __init__(self, api_key: str, base_url: str, chat_model: str, embedding_model: str, *,
                 embedding_dimensions: int, max_output_tokens: int, temperature: float,
                 thinking_level: str | None = None, thinking_budget: int | None = None,
                 timeout_seconds: float, retry_max_wait_seconds: float = 3.0,
                 transport: httpx.AsyncBaseTransport | None = None) -> None:
        self._chat_model = chat_model
        self.embedding_model = f"{embedding_model}@{embedding_dimensions}"
        self._embedding_model_name = embedding_model
        self._dimensions = embedding_dimensions
        self._retry_max_wait = retry_max_wait_seconds
        self._generation_config: dict = {"maxOutputTokens": max_output_tokens,
                                         "temperature": temperature}
        # Gemini 3.x takes thinkingLevel; 2.x / 3.1 take thinkingBudget. Send only one.
        if thinking_level:
            self._generation_config["thinkingConfig"] = {"thinkingLevel": thinking_level}
        elif thinking_budget is not None:
            self._generation_config["thinkingConfig"] = {"thinkingBudget": thinking_budget}
        self._client = httpx.AsyncClient(
            base_url=base_url.rstrip("/"), headers={"x-goog-api-key": api_key},
            timeout=httpx.Timeout(timeout_seconds, connect=10.0), transport=transport)

    async def generate(self, system_prompt: str, user_prompt: str, *,
                       json_output: bool = False,
                       max_output_tokens: int | None = None) -> GenerationResult:
        generation_config = dict(self._generation_config)
        if json_output:
            generation_config["responseMimeType"] = "application/json"
        if max_output_tokens:
            generation_config["maxOutputTokens"] = max_output_tokens
        data = await self._post(f"/models/{self._chat_model}:generateContent", {
            "systemInstruction": {"parts": [{"text": system_prompt}]},
            "contents": [{"role": "user", "parts": [{"text": user_prompt}]}],
            "generationConfig": generation_config,
        })
        candidates = data.get("candidates") or []
        if not candidates:
            # Prompt blocked by safety filters: callers degrade rather than show nothing.
            reason = (data.get("promptFeedback") or {}).get("blockReason", "no candidate")
            raise GeminiUnavailable("blocked", f"Gemini returned no answer ({reason})")
        parts = (candidates[0].get("content") or {}).get("parts") or []
        text = "".join(part.get("text", "") for part in parts if not part.get("thought")).strip()
        if not text:
            reason = candidates[0].get("finishReason", "empty")
            raise GeminiUnavailable("blocked", f"Gemini returned an empty answer ({reason})")
        usage = data.get("usageMetadata") or {}
        logger.info("Gemini generation done: model=%s prompt_tokens=%s output_tokens=%s",
                    self._chat_model, usage.get("promptTokenCount"),
                    usage.get("candidatesTokenCount"))
        return GenerationResult(text=text, model=self._chat_model)

    async def embed(self, texts: list[str], *, purpose: str = "document") -> list[list[float]]:
        task = "RETRIEVAL_QUERY" if purpose == "query" else "RETRIEVAL_DOCUMENT"
        vectors: list[list[float]] = []
        for start in range(0, len(texts), _BATCH):
            batch = texts[start:start + _BATCH]
            data = await self._post(f"/models/{self._embedding_model_name}:batchEmbedContents", {
                "requests": [{"model": f"models/{self._embedding_model_name}",
                              "content": {"parts": [{"text": text}]}, "taskType": task,
                              "outputDimensionality": self._dimensions} for text in batch]})
            embeddings = data.get("embeddings")
            if not isinstance(embeddings, list) or len(embeddings) != len(batch):
                raise GeminiUnavailable("unexpected_response",
                                        "Gemini returned an unexpected embedding response")
            vectors.extend(item.get("values") for item in embeddings)
        return vectors

    async def health(self) -> dict:
        try:
            response = await self._client.get(f"/models/{self._chat_model}", timeout=5.0)
        except Exception:  # noqa: BLE001 -- a diagnostic must never raise.
            return {"reachable": False, "problem": "network"}
        if response.status_code < 400:
            return {"reachable": True}
        return {"reachable": False, "problem": _classify(response)[0]}

    async def _post(self, path: str, body: dict) -> dict:
        operation = path.split(":")[-1]
        for attempt in (1, 2):
            try:
                response = await self._client.post(path, json=body)
            except httpx.TimeoutException as error:
                raise GeminiUnavailable("timeout", f"Gemini timed out on {operation}") from error
            except httpx.HTTPError as error:
                raise GeminiUnavailable("network", "Gemini is not reachable") from error
            if response.status_code < 400:
                return response.json()
            kind, wait = _classify(response)
            if attempt == 1 and kind in ("rate_limited", "provider_unavailable") \
                    and wait <= self._retry_max_wait:
                logger.warning("Gemini %s on %s; retrying once in %.1fs", kind, operation, wait)
                await asyncio.sleep(wait)
                continue
            logger.warning("Gemini %s failed: HTTP %s (%s)", operation, response.status_code, kind)
            raise GeminiUnavailable(kind, f"Gemini {operation} failed with HTTP "
                                          f"{response.status_code}")
        raise AssertionError("unreachable")


def _classify(response: httpx.Response) -> tuple[str, float]:
    """Maps an error response to a kind and a suggested retry wait, reading only Google's status,
    reason and retry metadata (never the human-readable message, which can quote the request)."""
    status = response.status_code
    try:
        error = response.json().get("error") or {}
    except ValueError:
        error = {}
    details = error.get("details") or []
    reasons = {detail.get("reason") for detail in details if isinstance(detail, dict)}
    quota_ids = " ".join(str(violation.get("quotaId", "")) for detail in details
                         if isinstance(detail, dict) for violation in detail.get("violations", []))
    retry_delay = next((detail.get("retryDelay") for detail in details if isinstance(detail, dict)
                        and detail.get("retryDelay")), None)
    wait = _seconds(retry_delay) if retry_delay else 1.0
    if status in (401, 403) or reasons & {"API_KEY_INVALID", "API_KEY_SERVICE_BLOCKED"}:
        return "invalid_credentials", wait
    if status == 404:
        return "model_unavailable", wait
    if status == 429:
        return ("quota_exhausted" if "PerDay" in quota_ids else "rate_limited"), wait
    if status >= 500:
        return "provider_unavailable", wait
    return "bad_request", wait


def _seconds(value: str) -> float:
    try:
        return float(str(value).rstrip("s"))
    except ValueError:
        return 1.0


def from_config() -> GeminiProvider | None:
    if not config.GEMINI_API_KEY:
        logger.warning("AI_PROVIDER=gemini but GEMINI_API_KEY is not set; AI runs degraded.")
        return None
    return GeminiProvider(
        config.GEMINI_API_KEY, config.GEMINI_BASE_URL, config.GEMINI_CHAT_MODEL,
        config.GEMINI_EMBEDDING_MODEL, embedding_dimensions=config.GEMINI_EMBEDDING_DIMENSIONS,
        max_output_tokens=config.GEMINI_MAX_OUTPUT_TOKENS, temperature=config.GEMINI_TEMPERATURE,
        thinking_level=config.GEMINI_THINKING_LEVEL, thinking_budget=config.GEMINI_THINKING_BUDGET,
        timeout_seconds=config.GEMINI_TIMEOUT_SECONDS,
        retry_max_wait_seconds=config.GEMINI_RETRY_MAX_WAIT_SECONDS)
