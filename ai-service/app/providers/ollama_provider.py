"""Local ModelProvider adapter for Ollama (ADR 0006). Everything runs on the developer's own
machine; no paid service and no data leaves it. Ollama-specific request/response shapes never
escape this module -- callers only see app.providers.base types.

Tuned for a CPU-only laptop shared with the rest of the platform: a bounded context window and
answer length keep latency and RAM predictable, and the model is unloaded after an idle period
(keep_alive) so its memory returns to the other services."""
import logging
import re

import httpx

from app import config
from app.providers.base import GenerationResult, ModelProvider

logger = logging.getLogger(__name__)

# Qwen3 and similar "thinking" models may emit a reasoning block; it must never reach a learner.
_THINK_BLOCK = re.compile(r"<think>.*?</think>\s*", re.DOTALL | re.IGNORECASE)


class OllamaUnavailable(RuntimeError):
    """Raised for connection failures, timeouts and non-2xx responses; callers degrade."""


class OllamaProvider(ModelProvider):
    name = "ollama"

    def __init__(self, base_url: str, chat_model: str, embedding_model: str, *,
                 num_ctx: int, num_predict: int, temperature: float, keep_alive: str,
                 timeout_seconds: float, embed_timeout_seconds: float,
                 query_prefix: str = "", document_prefix: str = "",
                 num_thread: int | None = None,
                 transport: httpx.AsyncBaseTransport | None = None) -> None:
        self._chat_model = chat_model
        self.embedding_model = embedding_model
        self._options = {"num_ctx": num_ctx, "num_predict": num_predict,
                         "temperature": temperature}
        if num_thread:
            self._options["num_thread"] = num_thread
        self._keep_alive = keep_alive
        self._query_prefix = query_prefix
        self._document_prefix = document_prefix
        self._embed_timeout = embed_timeout_seconds
        self._client = httpx.AsyncClient(base_url=base_url.rstrip("/"),
                                         timeout=httpx.Timeout(timeout_seconds, connect=5.0),
                                         transport=transport)

    async def generate(self, system_prompt: str, user_prompt: str, *,
                       json_output: bool = False,
                       max_output_tokens: int | None = None) -> GenerationResult:
        body = {
            "model": self._chat_model,
            "messages": [{"role": "system", "content": system_prompt},
                         {"role": "user", "content": user_prompt}],
            "stream": False,
            # Reasoning traces cost many CPU-seconds and are never shown; disable them.
            "think": False,
            "keep_alive": self._keep_alive,
            "options": ({**self._options, "num_predict": max_output_tokens}
                        if max_output_tokens else self._options),
        }
        if json_output:
            body["format"] = "json"
        data = await self._post("/api/chat", body)
        text = (data.get("message") or {}).get("content") or ""
        text = _THINK_BLOCK.sub("", text).strip()
        logger.info("Ollama generation done: model=%s prompt_tokens=%s output_tokens=%s "
                    "total_ms=%s", self._chat_model, data.get("prompt_eval_count"),
                    data.get("eval_count"), _ms(data.get("total_duration")))
        return GenerationResult(text=text, model=self._chat_model)

    async def embed(self, texts: list[str], *, purpose: str = "document") -> list[list[float]]:
        prefix = self._query_prefix if purpose == "query" else self._document_prefix
        data = await self._post("/api/embed", {
            "model": self.embedding_model,
            "input": [prefix + text for text in texts],
            "keep_alive": self._keep_alive,
        }, timeout=self._embed_timeout)
        vectors = data.get("embeddings")
        if not isinstance(vectors, list) or len(vectors) != len(texts):
            raise OllamaUnavailable("Ollama returned an unexpected embedding response")
        return vectors

    async def health(self) -> dict:
        try:
            response = await self._client.get("/api/tags", timeout=3.0)
            response.raise_for_status()
            installed = {model.get("name") for model in response.json().get("models", [])}
        except Exception:  # noqa: BLE001 -- a diagnostic must never raise.
            return {"reachable": False}
        wanted = [self._chat_model, self.embedding_model]
        missing = [model for model in wanted if not _installed(model, installed)]
        return {"reachable": True, "missingModels": missing}

    async def _post(self, path: str, body: dict, timeout: float | None = None) -> dict:
        try:
            response = await self._client.post(path, json=body, timeout=timeout)
        except httpx.TimeoutException as error:
            raise OllamaUnavailable(f"Ollama timed out on {path}") from error
        except httpx.HTTPError as error:
            raise OllamaUnavailable(f"Ollama is not reachable for {path}") from error
        if response.status_code >= 400:
            # Body may name a missing model; it never contains learner data or a secret.
            raise OllamaUnavailable(f"Ollama {path} failed with HTTP {response.status_code}: "
                                    f"{response.text[:200]}")
        return response.json()


def _installed(model: str, installed: set) -> bool:
    return model in installed or f"{model}:latest" in installed


def _ms(nanoseconds) -> int | None:
    return int(nanoseconds / 1_000_000) if isinstance(nanoseconds, (int, float)) else None


def from_config() -> OllamaProvider:
    return OllamaProvider(
        config.OLLAMA_BASE_URL, config.OLLAMA_CHAT_MODEL, config.OLLAMA_EMBEDDING_MODEL,
        num_ctx=config.OLLAMA_NUM_CTX, num_predict=config.OLLAMA_NUM_PREDICT,
        temperature=config.OLLAMA_TEMPERATURE, keep_alive=config.OLLAMA_KEEP_ALIVE,
        timeout_seconds=config.OLLAMA_TIMEOUT_SECONDS,
        embed_timeout_seconds=config.OLLAMA_EMBED_TIMEOUT_SECONDS,
        query_prefix=config.OLLAMA_EMBED_QUERY_PREFIX,
        document_prefix=config.OLLAMA_EMBED_DOCUMENT_PREFIX,
        num_thread=config.OLLAMA_NUM_THREAD)
