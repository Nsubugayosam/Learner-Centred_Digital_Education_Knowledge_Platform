import os

import pytest
import pytest_asyncio

# Must be set before any `app.*` module is imported -- app.config reads it at import time,
# exactly like every other service fails fast on a missing shared secret.
os.environ.setdefault("JWT_SECRET", "TEST-ONLY-AI-SECRET-NEVER-USE-IN-PRODUCTION-0123456789AB")
# Tests never reach a real model; provider-specific tests build their adapters explicitly.
os.environ.setdefault("AI_PROVIDER", "none")
os.environ.setdefault("DB_PASS", "test-only-placeholder-unused-until-a-real-db-fixture-points-here")

from app import config, db  # noqa: E402 -- must follow the env setup above.


@pytest_asyncio.fixture
async def ai_database(monkeypatch):
    """A disposable pgvector/pgvector:pg16 Postgres with ai_schema's real migrations applied.
    Skips cleanly if Docker is unavailable, matching this repo's own Testcontainers convention."""
    try:
        from testcontainers.postgres import PostgresContainer
    except ImportError:
        pytest.skip("testcontainers is not installed")

    try:
        container = PostgresContainer("pgvector/pgvector:pg16", driver=None)
        container.start()
    except Exception as exc:  # noqa: BLE001 -- no Docker daemon available in this environment.
        pytest.skip(f"Docker is not available for Testcontainers: {exc}")

    monkeypatch.setattr(config, "DB_HOST", container.get_container_host_ip())
    monkeypatch.setattr(config, "DB_PORT", container.get_exposed_port(5432))
    monkeypatch.setattr(config, "DB_NAME", container.dbname)
    monkeypatch.setattr(config, "DB_USER", container.username)
    monkeypatch.setattr(config, "DB_PASS", container.password)

    # The disposable container has no infra/postgres provisioning step (that script is what
    # creates ai_schema, owned by ai_service_db_user, in the real deployment -- AGENTS.md
    # §24-27) -- stand in for exactly that one step as the container's own superuser, plus the
    # pgvector extension. The migration itself never creates ai_schema (ai_service_db_user has
    # no database-level CREATE privilege in production, by design), only its tables.
    import psycopg
    admin_conn = await psycopg.AsyncConnection.connect(
        host=container.get_container_host_ip(), port=container.get_exposed_port(5432),
        dbname=container.dbname, user=container.username, password=container.password,
    )
    async with admin_conn:
        await admin_conn.execute("CREATE EXTENSION IF NOT EXISTS vector")
        await admin_conn.execute("CREATE SCHEMA IF NOT EXISTS ai_schema")
        await admin_conn.commit()

    await db.run_migrations()
    try:
        yield db
    finally:
        await db.close_pool()
        container.stop()
