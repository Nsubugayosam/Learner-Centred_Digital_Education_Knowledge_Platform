# ADR 0008: Laboratory asks the AI Service for an explanation, synchronously, over HTTP

Date: 2026-11-06. Status: Accepted under the project owner's delegation of 2026-11-03 (CHG-050),
implemented by CHG-065.

## Context

The Virtual Laboratory AI design (`docs/virtual-laboratory/08-ai-rag-design.md`) requires the
Laboratory to reuse the existing `ai-service` (LAB-SR-056) and to give it controlled context: the
experiment version, scientific model metadata and the trusted simulation state (section 16,
LAB-SR-057). It does not say which component makes the call.

Three properties constrain the answer:

- **The AI must explain the outcome the scientific model actually produced** (AGENTS.md 18, design
  section 30). The state it is told about has to be the state the server holds.
- **The AI must never see hidden scientific truth.** Every model deliberately hides parameters, such
  as the acid concentration a learner is supposed to work out.
- **An AI failure must not affect the experiment** (LAB-SR-060).

Today no business service calls another business service over HTTP. The only synchronous
service-to-service call in the platform is the Gateway to `authentication-service`. Backend domain
integration goes through Kafka (AGENTS.md 28), and AGENTS.md 29 warns against REST chains.

## Options considered

1. **The browser sends the state to `ai-service`.** Rejected. The browser already holds the
   observable state, but a learner could change it and be told about a flask that never turned pink.
   AGENTS.md 88: client context is not authorization. Design section 30 requires trusted runtime
   state to win.
2. **`ai-service` fetches the attempt from `laboratory-service`.** Rejected. It inverts ownership:
   `ai-service` would decide what Laboratory context is safe to read, and the hidden-parameter rule
   would be enforced by the consumer instead of the owner.
3. **Kafka.** Rejected. An explanation is a request the learner waits for, not a business fact.
   Publishing a question and awaiting an answer would rebuild request/response on a log.

## Decision

`laboratory-service` calls `ai-service` synchronously over HTTP, through Eureka, and builds the
request itself.

- Laboratory is the only component that decides what the model sees. It sends the experiment title,
  objective, procedure, the model key and version, the learner's observations and question, and
  `ScientificModel.explainable`: a view narrower than the one the learner sees, leaving out the
  numbers a calculation would need. It never sends the stored state or recorded readings.
- Keeping the learner's result theirs is enforced in code, not by prompt, because a prompt measurably
  failed (CHG-065). `ai-service` replaces any answer stating a number it was not given.
- AGENTS.md 30 permits synchronous HTTP for "selected explicit interactions where architecture
  requires immediate response". This is one, and it stays one hop: Gateway to Laboratory to AI. It
  is not domain-fact integration, which continues to use Kafka.
- The call has a bounded timeout and no retry. On timeout, error or an unavailable model, Laboratory
  returns a plain "explanation unavailable" and the attempt is untouched (LAB-SR-060). The
  experiment never depends on the AI being up.
- Timeouts nest, so each layer degrades before the one outside it gives up: the model limit in
  `ai-service` (100 s) < Laboratory (105 s) < Gateway (110 s) < frontend proxy (115 s).
- The Gateway gives this path its own route and circuit breaker, `laboratoryAiCB`. Sharing
  `laboratoryCB` would both cut answers off at 10 seconds and let slow answers open the breaker for
  all Laboratory traffic, so an AI problem could stop experiments.
- No transaction or pooled connection is held during the call.
- The answer is returned and not stored, following CHG-050's decision that AI conversation content
  is not retained. It produces no event and no evidence, so it can never reach Learner Progress.
- The AI is given the state as trusted fact and told to explain it, never to compute it. It cannot
  write anything: the endpoint is read-only with respect to the attempt (LAB-SR-058).

## Consequences

- One new runtime dependency, Laboratory on AI, which is explicitly optional at runtime.
- The first business-to-business synchronous call. If a second appears, revisit whether a shared
  client and a circuit breaker belong in a common module rather than in each service.
- `ai-service` gains a Laboratory-specific endpoint whose grounding source is the supplied
  simulation state rather than retrieved documents. This is deliberate: the trusted state is the
  authority (design section 30), and there is no Chemistry curriculum to retrieve anyway (RISK-028).
- Assessment-mode AI policy (LAB-SR-059) is not addressed here; no assessment mode exists yet.
