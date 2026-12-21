"""ai_schema connection pool and migration runner -- the Python equivalent of every other
service's Flyway setup, applied once at startup, same idempotent/ordered-file convention."""
import logging
from pathlib import Path

import psycopg
from pgvector.psycopg import register_vector_async
from psycopg_pool import AsyncConnectionPool

from app import config

logger = logging.getLogger(__name__)

_MIGRATIONS_DIR = Path(__file__).parent / "migrations"

_pool: AsyncConnectionPool | None = None


def _conninfo() -> str:
    # Read from the config module at call time (never frozen into a module-level constant) so
    # tests can point this at a disposable Testcontainers database before the pool opens.
    # psycopg.conninfo.make_conninfo quotes each value correctly (the "options" value below
    # contains a space, which breaks naive string interpolation into libpq keyword/value form).
    # search_path lists ai_schema first (so every unqualified table name resolves there), with
    # public second only so pgvector's type-name lookup (register_vector_async) can resolve the
    # unqualified `vector` type -- ai_service_db_user still has no grant on anything in public
    # beyond that bare type visibility (infra/postgres/provision-service-users.sql).
    return psycopg.conninfo.make_conninfo(
        host=config.DB_HOST, port=config.DB_PORT, dbname=config.DB_NAME,
        user=config.DB_USER, password=config.DB_PASS,
        options="-c search_path=ai_schema,public",
    )


async def _configure(conn: psycopg.AsyncConnection) -> None:
    await register_vector_async(conn)


async def open_pool() -> AsyncConnectionPool:
    global _pool
    if _pool is None:
        _pool = AsyncConnectionPool(_conninfo(), min_size=1, max_size=5,
                                     configure=_configure, open=False)
        await _pool.open(wait=True)
    return _pool


async def close_pool() -> None:
    global _pool
    if _pool is not None:
        await _pool.close()
        _pool = None


async def pool() -> AsyncConnectionPool:
    if _pool is None:
        raise RuntimeError("Database pool is not open yet.")
    return _pool


async def run_migrations() -> None:
    """Applies migrations/*.sql in filename order, tracked in schema_migrations -- never
    re-applies one already recorded, mirroring Flyway's own applied-once guarantee."""
    database_pool = await open_pool()
    async with database_pool.connection() as conn:
        await conn.execute("""
            CREATE TABLE IF NOT EXISTS schema_migrations (
                version TEXT PRIMARY KEY,
                applied_at TIMESTAMPTZ NOT NULL DEFAULT now()
            )
        """)
        async with conn.cursor() as cur:
            await cur.execute("SELECT version FROM schema_migrations")
            applied = {row[0] for row in await cur.fetchall()}
        for path in sorted(_MIGRATIONS_DIR.glob("*.sql")):
            if path.name in applied:
                continue
            logger.info("Applying ai_schema migration %s", path.name)
            async with conn.transaction():
                await conn.execute(path.read_text())
                await conn.execute(
                    "INSERT INTO schema_migrations (version) VALUES (%s)", (path.name,)
                )
