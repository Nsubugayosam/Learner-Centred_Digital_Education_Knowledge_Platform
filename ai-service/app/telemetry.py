"""OpenTelemetry wiring to the same Jaeger OTLP/HTTP collector every other service exports to."""
from opentelemetry import trace
from opentelemetry.exporter.otlp.proto.http.trace_exporter import OTLPSpanExporter
from opentelemetry.sdk.resources import SERVICE_NAME, Resource
from opentelemetry.sdk.trace import TracerProvider
from opentelemetry.sdk.trace.export import BatchSpanProcessor

from app.config import OTLP_TRACES_ENDPOINT


def configure() -> None:
    provider = TracerProvider(resource=Resource.create({SERVICE_NAME: "ai-service"}))
    provider.add_span_processor(BatchSpanProcessor(OTLPSpanExporter(endpoint=OTLP_TRACES_ENDPOINT)))
    trace.set_tracer_provider(provider)
