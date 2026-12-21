# ADR 0004: AI model provider is OpenAI, behind a provider-neutral adapter

Date: 2026-10-23. Status: Accepted by explicit project-owner instruction (Phase 5 kickoff).

## Context

`docs/platform/11-ai-rag-architecture.md` establishes that `ai-service` must exist, must be
implemented in Python, must support Retrieval-Augmented Generation, and must abstract model
providers behind a replaceable adapter (§71-74, §172 invariant 20: "Model-provider implementation
must remain replaceable"). It deliberately does not name a vendor — "the architecture does not
mandate one storage technology yet" is said explicitly of vector storage (§27), and the same
open-endedness applies to the model provider itself; no section commits to a specific company.

Calling an external AI provider is a new category of external dependency for this platform: every
other approved dependency so far (PostgreSQL, Kafka, Eureka, the existing authentication/gateway
foundations) is self-hosted infrastructure with no per-call cost, no third-party data transmission
agreement, and no vendor API key to provision. An LLM/embedding provider introduces all three. Per
AGENTS.md §100's stop conditions ("New external dependency with significant impact"), this was
raised to the project owner rather than decided unilaterally.

## Decision

The project owner selected **OpenAI** as the first concrete model-provider adapter, with these
explicit constraints carried into the implementation:

- OpenAI is implemented behind a provider-neutral interface (conceptually `ModelProvider`, with
  `generate(...)` and `embed(...)` operations). No domain or application code outside the adapter
  module may import or depend on an OpenAI-specific request/response type.
- Model names are configurable (environment/application configuration), never hardcoded string
  literals scattered through the codebase.
- Generation configuration (chat/completion model, temperature, etc.) and embedding configuration
  (embedding model, dimensionality) are kept separate — they are different concerns with different
  tuning needs, and conflating them would make a future provider swap or model upgrade harder.
- The adapter boundary must make it possible to add an Anthropic (or other) provider later without
  redesigning `ai-service` — callers depend on the interface, never the concrete adapter.

The API key is read from the `OPENAI_API_KEY` environment variable at startup. It is never
hardcoded, never logged, never printed, and `.env` (where the real value lives locally) stays
gitignored, consistent with every other secret in this repository (AGENTS.md's existing git/secret
discipline). If the key is absent, `ai-service` still starts and its health check still passes;
every AI-generation-dependent capability degrades gracefully (a clear "AI assistance is
temporarily unavailable" response) rather than crashing, per the architecture document's own AI
Dependency Principle (§143: "AI unavailable → Platform still teaches") and AGENTS.md's prohibition
on AI becoming a single point of failure for core education.

## Alternatives considered

**Anthropic** was the other option the owner was offered (this session's own tooling runs on
Claude models). OpenAI was chosen instead; the adapter boundary above exists specifically so this
choice is not a lock-in — adding an Anthropic adapter later is an additive module, not a redesign.

**Local/self-hosted model** was also offered and declined for the first slice. The architecture
document calls this a future possibility (§141-142), not an initial requirement, and it would have
required GPU/runtime resourcing decisions beyond what this ADR's owner-authorization covers.

**No provider yet (infrastructure-only first slice)** was offered as a way to defer this decision
entirely. The owner chose to proceed with a concrete provider now instead.

## Consequences

`ai-service` has a real, billable external dependency from its first implementation onward. Usage
must be monitored (AGENTS.md §101's "cost" and the architecture document's §101-103 cost
management section) once live generation is exercised beyond local testing. The adapter-boundary
discipline this ADR requires must be enforced in code review / self-review for every change to
`ai-service`: a provider-specific type leaking into `ai-service`'s application or domain layer is
a defect against this ADR, not a style preference.

## Related

ADR 0005 (vector storage). `docs/platform/11-ai-rag-architecture.md` §71-74 (model abstraction),
§104, §143, §172 invariant 15 (AI failure does not disable core education) and invariant 20
(provider replaceability). AGENTS.md §100 (stop conditions), §90 (sensitive data minimisation —
applies to what is sent to the external provider).
