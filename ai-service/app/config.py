"""Environment-driven configuration. No secret is ever hardcoded, logged, or printed (ADR 0004)."""
import os


def _require(name: str) -> str:
    value = os.environ.get(name)
    if not value:
        raise RuntimeError(f"{name} must be set")
    return value


# Same shared HS512 secret every other service validates bearer tokens against.
JWT_SECRET = _require("JWT_SECRET")

EUREKA_URL = os.environ.get("EUREKA_URL", "http://discovery-service:8761/eureka/")
SERVICE_PORT = int(os.environ.get("AI_SERVICE_PORT", "8086"))
INSTANCE_HOST = os.environ.get("AI_SERVICE_HOST", "ai-service")

OTLP_TRACES_ENDPOINT = os.environ.get(
    "OTEL_EXPORTER_OTLP_TRACES_ENDPOINT", "http://jaeger:4318/v1/traces"
)

def _float(name: str, default: str) -> float:
    return float(os.environ.get(name, default))


def _int(name: str, default: str) -> int:
    return int(os.environ.get(name, default))


# ADR 0006: which adapter serves generation and embeddings -- "ollama" (default, local),
# "gemini", "openai" or "none". An unreachable or unconfigured provider degrades, never fails.
AI_PROVIDER = (os.environ.get("AI_PROVIDER") or "ollama").strip().lower()
# Optional generation-only fallback, off by default. A cloud fallback (gemini / openai) is used
# only when AI_FALLBACK_CLOUD_AUTHORIZED=true, i.e. the data has been approved for cloud
# processing. Embeddings never fall back: retrieval must stay in one vector space.
AI_FALLBACK_PROVIDER = (os.environ.get("AI_FALLBACK_PROVIDER") or "").strip().lower() or None
AI_FALLBACK_CLOUD_AUTHORIZED = (os.environ.get("AI_FALLBACK_CLOUD_AUTHORIZED", "false")
                                .strip().lower() == "true")
# How many retrieved passages go into a prompt; smaller is faster on small or local models.
AI_RETRIEVAL_LIMIT = max(1, _int("AI_RETRIEVAL_LIMIT", "5"))

# Google Gemini (free tier available). The key is read only from the environment, sent only as a
# request header, and never logged or returned by any endpoint.
GEMINI_API_KEY = os.environ.get("GEMINI_API_KEY") or None
GEMINI_BASE_URL = os.environ.get("GEMINI_BASE_URL",
                                 "https://generativelanguage.googleapis.com/v1beta")
# Flash-Lite: the lightest Gemini text model; verified available to a new key on 2026-10-30
# (gemini-2.5-flash-lite is listed but refused to new users).
GEMINI_CHAT_MODEL = os.environ.get("GEMINI_CHAT_MODEL", "gemini-3.5-flash-lite")
GEMINI_EMBEDDING_MODEL = os.environ.get("GEMINI_EMBEDDING_MODEL", "gemini-embedding-001")
GEMINI_EMBEDDING_DIMENSIONS = _int("GEMINI_EMBEDDING_DIMENSIONS", "768")
GEMINI_MAX_OUTPUT_TOKENS = _int("GEMINI_MAX_OUTPUT_TOKENS", "1024")
GEMINI_TEMPERATURE = _float("GEMINI_TEMPERATURE", "0.3")
# Hidden reasoning costs time and quota and is never shown. Gemini 3.x takes thinkingLevel
# ("minimal" is fastest); 2.x / 3.1 take thinkingBudget (0 = off). Only one is sent: the level
# if set, otherwise the budget if set. Set GEMINI_THINKING_LEVEL= (empty) to use the budget.
GEMINI_THINKING_LEVEL = os.environ.get("GEMINI_THINKING_LEVEL", "minimal").strip() or None
GEMINI_THINKING_BUDGET = (int(os.environ["GEMINI_THINKING_BUDGET"])
                          if os.environ.get("GEMINI_THINKING_BUDGET", "").strip() else None)
# One short retry for transient rate limits / overload; daily quota exhaustion is not retried.
GEMINI_RETRY_MAX_WAIT_SECONDS = _float("GEMINI_RETRY_MAX_WAIT_SECONDS", "3")
GEMINI_TIMEOUT_SECONDS = _float("GEMINI_TIMEOUT_SECONDS", "60")

# Ollama (local, no key). Defaults suit a 16 GB CPU-only laptop running the rest of the stack.
OLLAMA_BASE_URL = os.environ.get("OLLAMA_BASE_URL", "http://host.docker.internal:11434")
OLLAMA_CHAT_MODEL = os.environ.get("OLLAMA_CHAT_MODEL", "qwen3:1.7b")
OLLAMA_EMBEDDING_MODEL = os.environ.get("OLLAMA_EMBEDDING_MODEL", "nomic-embed-text")
OLLAMA_NUM_CTX = _int("OLLAMA_NUM_CTX", "4096")
OLLAMA_NUM_PREDICT = _int("OLLAMA_NUM_PREDICT", "384")
OLLAMA_TEMPERATURE = _float("OLLAMA_TEMPERATURE", "0.3")
OLLAMA_KEEP_ALIVE = os.environ.get("OLLAMA_KEEP_ALIVE", "5m")
OLLAMA_NUM_THREAD = _int("OLLAMA_NUM_THREAD", "0") or None
OLLAMA_TIMEOUT_SECONDS = _float("OLLAMA_TIMEOUT_SECONDS", "100")
OLLAMA_EMBED_TIMEOUT_SECONDS = _float("OLLAMA_EMBED_TIMEOUT_SECONDS", "60")
# nomic-embed-text is trained with these task prefixes; set both empty for models without them.
OLLAMA_EMBED_QUERY_PREFIX = os.environ.get("OLLAMA_EMBED_QUERY_PREFIX", "search_query: ")
OLLAMA_EMBED_DOCUMENT_PREFIX = os.environ.get("OLLAMA_EMBED_DOCUMENT_PREFIX", "search_document: ")

# ADR 0004: absent key -> graceful degradation, never a startup failure. Generation and embedding
# configuration stay separate, since they are different concerns with different tuning needs.
OPENAI_API_KEY = os.environ.get("OPENAI_API_KEY") or None
OPENAI_CHAT_MODEL = os.environ.get("OPENAI_CHAT_MODEL", "gpt-4o-mini")
OPENAI_EMBEDDING_MODEL = os.environ.get("OPENAI_EMBEDDING_MODEL", "text-embedding-3-small")
# The chunks table's vector column width is fixed at this dimension (see migrations/0001). A
# model with a different output size needs a new migration/re-index, per the architecture
# document's own embedding-model-versioning note (docs/platform/11-ai-rag-architecture.md §26).
OPENAI_EMBEDDING_DIMENSIONS = int(os.environ.get("OPENAI_EMBEDDING_DIMENSIONS", "1536"))

# ADR 0005: ai_schema in the existing single-instance database, same role/connection shape as
# every other service.
DB_HOST = os.environ.get("DB_HOST", "postgres")
DB_PORT = os.environ.get("DB_PORT", "5432")
DB_NAME = os.environ.get("DB_NAME", "education_platform_db")
DB_USER = os.environ.get("DB_USER", "ai_service_db_user")
DB_PASS = _require("DB_PASS")

# Hint mode's maximum hint level per interaction (architecture doc §45 gives no number).
HINT_MAX_LEVEL = max(1, int(os.environ.get("AI_HINT_MAX_LEVEL", "3")))
HINT_TTL_SECONDS = max(60, int(os.environ.get("AI_HINT_TTL_SECONDS", "1800")))

KAFKA_BROKERS = os.environ.get("KAFKA_BROKERS", "kafka:9092")
KNOWLEDGE_EVENTS_TOPIC = "education.knowledge.events"
KNOWLEDGE_EVENTS_DLT_TOPIC = "education.knowledge.events.dlt"
KAFKA_CONSUMER_GROUP = "ai-service-group"

# Knowledge Service remains authoritative for curriculum/library content (AGENTS.md §7/§79);
# this is only where the indexer fetches already-published content after a genuine Kafka event,
# never a polling trigger (docs/platform/11-ai-rag-architecture.md §19).
KNOWLEDGE_SERVICE_URL = os.environ.get("KNOWLEDGE_SERVICE_URL", "http://knowledge-service:8083")
