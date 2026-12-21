"""Test doubles implementing the provider-neutral interface directly -- proves the application
code only ever depends on app.providers.base, never an OpenAI-specific type."""
import hashlib

from app.providers.base import GenerationResult, ModelProvider


def _deterministic_vector(text: str, dimensions: int = 1536) -> list[float]:
    """A stable, content-derived fake embedding -- same text always maps to the same vector, and
    different text maps to a detectably different one, without needing a real model."""
    digest = hashlib.sha256(text.encode("utf-8")).digest()
    values = [digest[i % len(digest)] / 255.0 for i in range(dimensions)]
    return values


class FakeProvider(ModelProvider):
    embedding_model = "test-model"
    name = "fake"

    def __init__(self, generated_text: str = "A fake grounded explanation.") -> None:
        self.generated_text = generated_text
        self.generate_calls: list[tuple[str, str]] = []
        self.embed_calls: list[list[str]] = []
        self.generate_kwargs: list[dict] = []

    async def generate(self, system_prompt: str, user_prompt: str, *,
                       json_output: bool = False,
                       max_output_tokens: int | None = None) -> GenerationResult:
        self.generate_calls.append((system_prompt, user_prompt))
        self.generate_kwargs.append({"json_output": json_output,
                                     "max_output_tokens": max_output_tokens})
        return GenerationResult(text=self.generated_text, model="fake-model")

    async def embed(self, texts: list[str], *, purpose: str = "document") -> list[list[float]]:
        self.embed_calls.append(list(texts))
        return [_deterministic_vector(text) for text in texts]


class FailingProvider(ModelProvider):
    """Fails at every operation -- simulates a total provider outage."""

    async def generate(self, system_prompt: str, user_prompt: str, *,
                       json_output: bool = False,
                       max_output_tokens: int | None = None) -> GenerationResult:
        raise RuntimeError("simulated provider outage")

    async def embed(self, texts: list[str], *, purpose: str = "document") -> list[list[float]]:
        raise RuntimeError("simulated provider outage")


class FailingGenerationProvider(ModelProvider):
    embedding_model = "test-model"
    """Embeddings work normally (so retrieval succeeds and finds real sources); only the
    generation call fails -- isolates the "grounded retrieval, failed generation" case."""

    async def generate(self, system_prompt: str, user_prompt: str, *,
                       json_output: bool = False,
                       max_output_tokens: int | None = None) -> GenerationResult:
        raise RuntimeError("simulated generation outage")

    async def embed(self, texts: list[str], *, purpose: str = "document") -> list[list[float]]:
        return [_deterministic_vector(text) for text in texts]
