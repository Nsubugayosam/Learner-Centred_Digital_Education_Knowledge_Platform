"""Provider selection (ADR 0006). AI_PROVIDER picks the adapter (default: local Ollama); everything
else in the service depends only on app.providers.base.ModelProvider, so switching local model or
cloud provider is configuration, not code."""
import logging

from app import config
from app.providers.base import GenerationResult, ModelProvider

logger = logging.getLogger(__name__)
_CLOUD = {"gemini", "openai"}
_provider: ModelProvider | None = None
_resolved = False


class GenerationFallback(ModelProvider):
    """Uses the fallback only for generation, only after the primary fails. Embeddings always come
    from the primary, because retrieval must compare vectors from one model."""

    def __init__(self, primary: ModelProvider, fallback: ModelProvider) -> None:
        self._primary = primary
        self._fallback = fallback
        self.name = f"{primary.name} (fallback: {fallback.name})"
        self.embedding_model = primary.embedding_model

    async def generate(self, system_prompt: str, user_prompt: str, *,
                       json_output: bool = False,
                       max_output_tokens: int | None = None) -> GenerationResult:
        try:
            return await self._primary.generate(system_prompt, user_prompt,
                                                json_output=json_output,
                                                max_output_tokens=max_output_tokens)
        except Exception as error:  # noqa: BLE001 -- the fallback decides; it may also fail.
            logger.warning("Primary provider %s failed (%s); using fallback %s.",
                           self._primary.name, type(error).__name__, self._fallback.name)
            return await self._fallback.generate(system_prompt, user_prompt,
                                                 json_output=json_output,
                                                 max_output_tokens=max_output_tokens)

    async def embed(self, texts: list[str], *, purpose: str = "document") -> list[list[float]]:
        return await self._primary.embed(texts, purpose=purpose)

    async def health(self) -> dict:
        return {**await self._primary.health(), "fallback": self._fallback.name}


def _build(choice: str) -> ModelProvider | None:
    if choice == "ollama":
        from app.providers.ollama_provider import from_config
        return from_config()
    if choice == "gemini":
        from app.providers.gemini_provider import from_config
        return from_config()
    if choice == "openai" and config.OPENAI_API_KEY:
        from app.providers.openai_provider import OpenAIProvider
        return OpenAIProvider(api_key=config.OPENAI_API_KEY)
    return None


def default_provider() -> ModelProvider | None:
    """Returns the configured provider, or None when AI is not configured. None is a graceful-
    degradation signal (ADR 0004): callers answer honestly instead of failing."""
    global _provider, _resolved
    if _resolved:
        return _provider
    _provider = _build(config.AI_PROVIDER)
    fallback_choice = config.AI_FALLBACK_PROVIDER
    if _provider is not None and fallback_choice and fallback_choice != config.AI_PROVIDER:
        if fallback_choice in _CLOUD and not config.AI_FALLBACK_CLOUD_AUTHORIZED:
            logger.warning("Fallback to %s is configured but not used: cloud processing has not "
                           "been authorised (AI_FALLBACK_CLOUD_AUTHORIZED).", fallback_choice)
        else:
            fallback = _build(fallback_choice)
            if fallback is not None:
                _provider = GenerationFallback(_provider, fallback)
    _resolved = True
    logger.info("AI provider: %s", _provider.name if _provider else "none (degraded mode)")
    return _provider


def reset_for_tests() -> None:
    global _provider, _resolved
    _provider, _resolved = None, False
