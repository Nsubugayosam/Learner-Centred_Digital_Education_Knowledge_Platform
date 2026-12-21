# ADR 0002: Consolidate Curriculum, Library and Assessment deployment boundaries

Date: 2026-10-16. Status: Accepted by explicit project-owner instruction (CHG-019).

## Context

The current product has more deployable business services than its operational maturity requires.
Curriculum and Library already provide verified discovery/reading capabilities. Learning provides
verified personal goals, activities, practice and revision. The uncommitted Assessment foundation
has twelve passing question-authoring integration/security tests but has never been deployed.
Domain authority must survive consolidation; a domain boundary does not imply a deployment boundary.

## Decision

Keep Learner independent. Deploy Curriculum and Library as modules of knowledge-service. Deploy
Assessment inside learning-service, retaining its exclusive authority over official results.
Authentication, Gateway, Discovery and unrelated future domains remain separate and unchanged in role.
Keep existing versioned public routes. Gateway sends curriculum/library routes to Knowledge and
assessment routes to Learning. Java packages preserve module identity and scoped error handling.
No module may import another module's persistence internals or manipulate its tables.

Knowledge owns knowledge_schema. Preserve the applied Curriculum V1-V2 and Library V1-V3 bytes
and checksums in separate Flyway locations/history tables. An administrator-only, transactional,
guarded migration moves existing tables, indexes and histories into knowledge_schema; it never
copies/deletes learner rows or resets volumes. Rehearse against disposable PostgreSQL before live
execution, retain a database backup and compare rows/history before and after. Empty legacy schemas
may remain as inert migration evidence; their roles lose access to moved objects. Fresh databases
run the same preserved migrations directly in knowledge_schema. No cross-module foreign keys are
introduced. Assessment's never-deployed migration becomes Learning V5 with assessment-prefixed
tables; Learning V1-V4 remain byte-identical.

Keep education.learner.events and the Library projection's existing consumer-group offsets during
cutover. The historical library-service-group name is an intentional durable subscription identity,
not a deployable. Keep existing learning outbox and education.learning.events. No internal Kafka
link exists between the merged modules, so none is added or simulated. Future external Assessment
facts retain the documented education.assessment.events contract when implemented.

## Alternatives and consequences

Separate deployments add avoidable operational overhead. A temporary two-schema Knowledge service
would avoid moving tables but require dual persistence configuration or an ambiguous search path.
The chosen single-schema move preserves rows, identifiers, constraints and history while permitting
one connection pool and normal local transactions. Separate migration histories avoid rewriting
applied migrations. A whole-platform monolith is outside approval and would weaken ownership.

Rollback before new writes is a transactional reverse table/history move plus restoration of the
previous owners and deployments; never restore over newer writes without a reconciliation plan.
Any unexpected object, mixed migration state, failed rehearsal or changed checksum blocks cutover.
Deployment and schema-isolation tests plus source-boundary tests guard the consolidated result.

## Future extraction

Extraction is optional and requires a new approved change supported by independent scaling,
ownership, security, availability, transactional needs, external integration, high-stakes assessment
requirements or deployment lifecycle. Do not recreate the removed standalone services by default.

## Continuation

Resume CHG-018 question-authoring verification in the Learning assessment module, then the remaining
Phase 3 assessment lifecycle. Phase 2's completed work is preserved, not restarted.
