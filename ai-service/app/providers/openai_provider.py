"""Cloud ModelProvider adapter for OpenAI (ADR 0004; kept as a switchable option by ADR 0006).
OpenAI-specific types (the `openai` SDK's request/response objects) must never escape this
module -- every method returns only the provider-neutral shapes defined in app.providers.base."""
from openai import AsyncOpenAI

from app.config import OPENAI_CHAT_MODEL, OPENAI_EMBEDDING_MODEL
from app.providers.base import GenerationResult, ModelProvider


class OpenAIProvider(ModelProvider):
    name = "openai"

    def __init__(self, api_key: str, chat_model: str = OPENAI_CHAT_MODEL,
                 embedding_model: str = OPENAI_EMBEDDING_MODEL) -> None:
        self._client = AsyncOpenAI(api_key=api_key)
        self._chat_model = chat_model
        self.embedding_model = embedding_model

    async def generate(self, system_prompt: str, user_prompt: str, *,
                       json_output: bool = False,
                       max_output_tokens: int | None = None) -> GenerationResult:
        extra = {"response_format": {"type": "json_object"}} if json_output else {}
        if max_output_tokens:
            extra["max_tokens"] = max_output_tokens
        response = await self._client.chat.completions.create(
            model=self._chat_model,
            messages=[
                {"role": "system", "content": system_prompt},
                {"role": "user", "content": user_prompt},
            ],
            **extra,
        )
        return GenerationResult(text=response.choices[0].message.content or "",
                                 model=self._chat_model)

    async def embed(self, texts: list[str], *, purpose: str = "document") -> list[list[float]]:
        response = await self._client.embeddings.create(model=self.embedding_model, input=texts)
        return [item.embedding for item in response.data]
