"""Retrieval over only approved/published content: every row in `chunks` already came from a
genuine ConceptPublished/ResourcePublished event (step 10's constraint is satisfied by
construction, not by a separate filter), and this query additionally restricts to
`embedding_status = 'EMBEDDED'` (never a PENDING/FAILED row -- nothing not yet genuinely
embedded is ever returned) and the same PUBLIC/AUTHENTICATED access_classification convention
Knowledge Service's own read paths already use."""
from dataclasses import dataclass

from pgvector import Vector

from app import config, db
from app.providers.base import ModelProvider


@dataclass(frozen=True)
class RetrievedChunk:
    source_type: str
    source_id: str
    concept_id: str | None
    resource_id: str | None
    title: str | None
    content: str


async def retrieve(provider: ModelProvider, question: str, *, concept_id: str | None = None,
                    resource_id: str | None = None, limit: int | None = None) -> list[RetrievedChunk]:
    limit = limit or config.AI_RETRIEVAL_LIMIT
    [query_vector] = await provider.embed([question], purpose="query")
    # Only compare vectors from the same embedding model (ADR 0006): a model switch never mixes
    # spaces, and rows not yet re-embedded simply are not retrievable until they are.
    conditions = ["embedding_status = 'EMBEDDED'", "embedding_model = %s",
                  "access_classification IN ('PUBLIC', 'AUTHENTICATED')"]
    params: list = [provider.embedding_model]
    if concept_id is not None:
        conditions.append("concept_id = %s")
        params.append(concept_id)
    if resource_id is not None:
        conditions.append("resource_id = %s")
        params.append(resource_id)
    where = " AND ".join(conditions)
    # psycopg's pgvector dumper only recognises Vector/ndarray, never a bare Python list --
    # without this wrapper the parameter silently binds as a plain `double precision[]` array
    # and pgvector's `<=>` operator has no matching overload (psycopg.errors.UndefinedFunction).
    params.extend([Vector(query_vector), limit])

    pool = await db.pool()
    async with pool.connection() as conn, conn.cursor() as cur:
        await cur.execute(
            f"""
            SELECT source_type, source_id, concept_id, resource_id, title, content
            FROM chunks WHERE {where}
            ORDER BY embedding <=> %s LIMIT %s
            """,
            params,
        )
        rows = await cur.fetchall()
    return [
        RetrievedChunk(source_type=row[0], source_id=str(row[1]),
                        concept_id=str(row[2]) if row[2] else None,
                        resource_id=str(row[3]) if row[3] else None,
                        title=row[4], content=row[5])
        for row in rows
    ]
