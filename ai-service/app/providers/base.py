"""ADR 0004/0006: a provider-neutral interface. No application or domain code outside this package
and its concrete adapters may import a provider-specific request/response type -- everything
else depends only on what is defined here."""
from abc import ABC, abstractmethod
from dataclasses import dataclass


@dataclass(frozen=True)
class GenerationResult:
    text: str
    model: str


class ModelProvider(ABC):
    """Generation and embedding are kept as separate operations (never one combined call) --
    they are different concerns with different tuning needs (ADR 0004)."""

    #: Identifies the vector space of this provider's embeddings. Retrieval only ever compares
    #: vectors produced by the same embedding model, so switching models never mixes spaces.
    embedding_model: str = "unknown"
    #: Short, non-secret name for diagnostics (e.g. "ollama", "openai").
    name: str = "unknown"

    @abstractmethod
    async def generate(self, system_prompt: str, user_prompt: str, *,
                       json_output: bool = False,
                       max_output_tokens: int | None = None) -> GenerationResult:
        """json_output asks for a single JSON object (callers still validate it); max_output_tokens
        caps this answer below the provider default, e.g. so a hint cannot become a solution."""

    @abstractmethod
    async def embed(self, texts: list[str], *, purpose: str = "document") -> list[list[float]]:
        """purpose is "document" for indexed content or "query" for a learner question; models
        that need different prefixes for the two (e.g. nomic-embed-text) use it, others ignore it."""

    async def health(self) -> dict:
        """Non-secret readiness details for the status endpoint; never raises."""
        return {"reachable": True}
