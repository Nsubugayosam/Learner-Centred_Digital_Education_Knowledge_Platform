"""Service registration against the same Eureka discovery-service every other service uses.
A registration failure must never crash this process -- logged and retried by the client's own
background heartbeat, never treated as fatal (AGENTS.md's AI-must-not-become-a-single-point-of-
failure principle extends to this service's own infrastructure wiring, not just model calls)."""
import logging

import py_eureka_client.eureka_client as eureka_client

from app.config import EUREKA_URL, INSTANCE_HOST, SERVICE_PORT

logger = logging.getLogger(__name__)

_APP_NAME = "ai-service"


async def register() -> None:
    try:
        await eureka_client.init_async(
            eureka_server=EUREKA_URL,
            app_name=_APP_NAME,
            instance_host=INSTANCE_HOST,
            instance_port=SERVICE_PORT,
            health_check_url=f"http://{INSTANCE_HOST}:{SERVICE_PORT}/actuator/health",
        )
    except Exception:  # noqa: BLE001 -- registration must never crash the process.
        logger.exception("Eureka registration failed; continuing without discovery.")


async def deregister() -> None:
    try:
        await eureka_client.stop_async()
    except Exception:  # noqa: BLE001
        logger.exception("Eureka deregistration failed.")
