"""Fetches already-published Knowledge content *after* a genuine Kafka publish event -- never a
polling trigger (docs/platform/11-ai-rag-architecture.md §19: "Retrieve/receive authorised
content" is the step that follows the event, not a replacement for it). Knowledge Service
remains authoritative for the content; this client only ever reads its public/authenticated read
surface, never its persistence internals (AGENTS.md §7/§79)."""
import time

import httpx
import jwt

from app.config import JWT_SECRET, KNOWLEDGE_SERVICE_URL


def _service_token() -> str:
    """A short-lived, self-signed token for this backend-to-backend call only -- ai-service
    already holds the same shared HS512 secret it uses to validate incoming tokens, so no new
    credential type is introduced. Carries no learner authorities; it only needs to satisfy
    Knowledge Service's `.authenticated()` gate on the content endpoint, not any specific one."""
    now = int(time.time())
    claims = {"sub": "ai-service", "userId": "ai-service", "authorities": [], "roles": [],
              "iat": now, "exp": now + 30}
    return jwt.encode(claims, JWT_SECRET, algorithm="HS512")


async def fetch_concept(concept_id: str) -> dict | None:
    """Public read -- no auth required. Returns None if the concept is unavailable (e.g. it was
    archived between the event firing and this fetch); the caller must skip indexing, not fail."""
    async with httpx.AsyncClient(base_url=KNOWLEDGE_SERVICE_URL, timeout=10.0) as client:
        response = await client.get(f"/api/v1/curriculum/concepts/{concept_id}")
    if response.status_code == 404:
        return None
    response.raise_for_status()
    return response.json()


async def fetch_resource_metadata(resource_id: str) -> dict | None:
    async with httpx.AsyncClient(base_url=KNOWLEDGE_SERVICE_URL, timeout=10.0) as client:
        response = await client.get(f"/api/v1/library/resources/{resource_id}")
    if response.status_code == 404:
        return None
    response.raise_for_status()
    return response.json()


async def fetch_resource_content(resource_id: str) -> str | None:
    """Authenticated -- mints a short-lived service token for this one call only."""
    headers = {"Authorization": f"Bearer {_service_token()}"}
    async with httpx.AsyncClient(base_url=KNOWLEDGE_SERVICE_URL, timeout=10.0) as client:
        response = await client.get(
            f"/api/v1/library/resources/{resource_id}/content", headers=headers
        )
    if response.status_code == 404:
        return None
    response.raise_for_status()
    body = response.json()
    paragraphs = body.get("paragraphs")
    if isinstance(paragraphs, list):
        return "\n\n".join(str(item) for item in paragraphs)
    return body.get("content") or body.get("text")
