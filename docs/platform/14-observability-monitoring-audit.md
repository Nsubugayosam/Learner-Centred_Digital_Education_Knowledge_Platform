# OBSERVABILITY, MONITORING & AUDIT ARCHITECTURE

## Learner-Centred Digital Education and Knowledge Platform

**Document:** Observability, Monitoring & Audit Architecture  
**Version:** 1.0  
**Status:** Architecture Baseline  
**Primary Scope:** Logs, Metrics, Traces, Health, Alerting, Audit, Event Monitoring  
**Related Infrastructure:** API Gateway, Spring Boot Services, Python AI Service, Kafka, PostgreSQL, Object Storage, Future Virtual Laboratory  
**Primary Principle:** Operational visibility must support reliability and accountability without exposing unnecessary learner data.

> Deployment alignment (CHG-019, owner-approved 2026-10-16): Curriculum and Library are
> separate modules of `knowledge-service`; Assessment is a module of `learning-service`.
> Domain authority and requirement IDs are unchanged. See [ADR 0002](../adr/0002-consolidate-knowledge-and-assessment.md).

---

# 1. Purpose

This document defines how the platform observes, monitors and audits its technical and business operations.

It establishes:

- application logging;
- structured logs;
- metrics;
- distributed tracing;
- correlation identifiers;
- health checks;
- service dashboards;
- Kafka monitoring;
- database monitoring;
- API monitoring;
- AI monitoring;
- object-storage monitoring;
- frontend observability;
- alerting;
- incident diagnostics;
- security monitoring;
- audit architecture;
- learner-data protection in telemetry;
- future Virtual Laboratory observability;
- service-level objectives;
- operational ownership.

The platform should provide enough visibility to answer:

> **What is happening?**

> **Where is it failing?**

> **Why is it failing?**

> **Who performed an important action?**

without turning observability systems into uncontrolled copies of sensitive learner data.

---

# 2. Observability vs Monitoring vs Audit

These concepts are related but distinct.

## Observability

Provides enough signals to understand internal system behaviour.

Primary signals:

```text id="obs001"
Logs
Metrics
Traces
```

---

## Monitoring

Evaluates system signals to determine:

- health;
- performance;
- availability;
- abnormal conditions.

---

## Audit

Records significant business, administrative and security actions for accountability.

Audit answers:

> **Who did what, to which important resource, and when?**

Audit is not simply another application log.

---

# 3. Core Operational Principle

Every important request should be traceable conceptually through:

```text id="obs002"
Client
  ↓
API Gateway
  ↓
Owning Service
  ↓
Database / Object Storage
  ↓
Outbox
  ↓
Kafka
  ↓
Consumer
```

Where useful, the platform should be able to connect these operations through:

```text id="obs003"
Correlation ID
Trace ID
Event ID
```

---

# 4. Observability Goals

The architecture should support:

1. rapid detection of failures;
2. diagnosis of cross-service problems;
3. visibility into Kafka processing;
4. visibility into database health;
5. visibility into AI behaviour;
6. monitoring of learner-facing availability;
7. security-event detection;
8. performance analysis;
9. capacity planning;
10. accountability through audit records;
11. protection of sensitive learner information.

---

# 5. Three Primary Observability Signals

The platform should capture:

```text id="obs004"
Logs
Metrics
Traces
```

Each serves a different purpose.

---

# 6. Logs

Logs describe discrete technical events.

Examples:

```text id="obs005"
Request received
Resource failed to load
Kafka event processed
Database operation failed
AI provider timed out
```

Logs should be structured rather than free-form where practical.

---

# 7. Metrics

Metrics represent numerical measurements over time.

Examples:

```text id="obs006"
request_count
request_latency
error_rate
kafka_consumer_lag
database_connection_count
ai_request_latency
```

Metrics are suitable for:

- dashboards;
- alerts;
- trends.

---

# 8. Traces

Distributed tracing shows the path of a request across components.

Example:

```text id="obs007"
Next.js
  ↓
API Gateway
  ↓
Assessment module in Learning Service
  ↓
PostgreSQL
```

followed asynchronously by:

```text id="obs008"
AssessmentMarked
  ↓
Kafka
  ↓
Learner Progress
```

---

# 9. Correlation ID

Every incoming request should have a correlation identifier.

Conceptually:

```text id="obs009"
X-Correlation-Id
```

If absent, the Gateway may generate one.

The same identifier should be propagated through:

- application logs;
- domain events;
- downstream processing;
- error responses where appropriate.

---

# 10. Trace ID vs Correlation ID

A tracing platform may generate:

```text id="obs010"
trace_id
span_id
```

while the business/application architecture may use:

```text id="obs011"
correlation_id
```

Both may coexist.

Correlation IDs are particularly useful when asynchronous events continue after the original HTTP trace.

---

# 11. Event ID

Every Kafka event has:

```text id="obs012"
eventId
```

Operational logs for event processing should include:

```text id="obs013"
eventId
eventType
eventVersion
correlationId
consumer
```

---

# 12. Structured Logging

Services should prefer machine-readable structured logs.

Conceptually:

```json id="obs014"
{
  "timestamp": "...",
  "level": "INFO",
  "service": "learning-service",
  "correlationId": "corr-123",
  "event": "assessment_submitted",
  "assessmentId": "ASM-1",
  "submissionId": "SUB-1"
}
```

Avoid requiring operators to parse arbitrary text.

---

# 13. Standard Log Fields

Useful common fields include:

```text id="obs015"
timestamp
level
service
environment
correlationId
traceId
eventId
eventType
requestPath
httpMethod
statusCode
durationMs
```

Domain identifiers may be added when appropriate.

---

# 14. Sensitive Log Restrictions

Logs must not routinely contain:

- passwords;
- authentication tokens;
- refresh tokens;
- private keys;
- full learner notes;
- private AI conversations;
- full assessment submissions;
- payment credentials;
- full restricted resources.

---

# 15. Personal Identifiers in Logs

Where possible, prefer stable IDs such as:

```text id="obs016"
learnerId = L123
```

over:

```text id="obs017"
learnerName = ...
email = ...
phoneNumber = ...
```

unless identifying information is genuinely necessary for a controlled diagnostic purpose.

---

# 16. Log Levels

Recommended conceptual levels:

```text id="obs018"
TRACE
DEBUG
INFO
WARN
ERROR
```

Production systems should not normally operate with highly verbose sensitive debug logging enabled.

---

# 17. INFO Logging

Suitable for meaningful lifecycle events such as:

- service startup;
- completed business operation;
- event publication;
- configuration summary without secrets.

Avoid logging every insignificant internal method call.

---

# 18. WARN Logging

Suitable for:

- unusual but recoverable conditions;
- retry attempt;
- degraded dependency;
- stale projection;
- approaching quota/capacity.

---

# 19. ERROR Logging

Suitable for failures requiring investigation.

Examples:

- database transaction failure;
- Kafka publication failure;
- unhandled exception;
- AI provider failure after retries.

---

# 20. Error Logging Principle

One failure should not be logged repeatedly at every layer without value.

Avoid producing ten stack traces for one failed request.

---

# 21. Exception Handling

Exceptions should be:

- handled at appropriate boundaries;
- mapped to safe API errors;
- logged with correlation IDs;
- monitored through error metrics.

Internal stack traces should not be returned to users.

---

# 22. API Gateway Monitoring

The API Gateway should expose operational metrics such as:

```text id="obs019"
request_count
request_rate
response_status
latency
rate_limit_rejection_count
authentication_failure_count
upstream_error_count
```

---

# 23. Gateway Dashboard

A Gateway dashboard may show:

```text id="obs020"
Requests / second
p50 latency
p95 latency
p99 latency
4xx rate
5xx rate
Top routes
Authentication failures
```

---

# 24. Service Metrics

Every business service should provide common metrics.

Examples:

```text id="obs021"
http_requests_total
http_request_duration
error_count
database_query_latency
active_db_connections
kafka_events_published
kafka_events_consumed
```

---

# 25. Business Metrics vs Technical Metrics

Technical metrics answer:

> Is the service healthy?

Business metrics answer:

> What is happening in the product?

They should not be confused.

Example technical:

```text id="obs022"
assessment_module_request_latency
```

Example business:

```text id="obs023"
assessments_submitted
```

---

# 26. Business Metrics Should Not Become Learning Truth

Example:

```text id="obs024"
practice_sessions_started = 100
```

does not imply:

```text id="obs025"
100 successful learning outcomes
```

Educational interpretation remains in Learner Progress.

---

# 27. Health Checks

Services should expose health endpoints.

For Spring Boot services, this may use:

```text id="obs026"
/actuator/health
```

or equivalent.

---

# 28. Liveness

Liveness answers:

> Is this service process running and capable of continuing?

A failed liveness check may justify restarting the process.

---

# 29. Readiness

Readiness answers:

> Is this service currently able to serve traffic?

A service may be alive but not ready because:

- database unavailable;
- required configuration missing;
- Kafka unavailable for a critical function.

---

# 30. Dependency Health

Health responses may consider:

- PostgreSQL;
- Kafka;
- object storage;
- external AI provider;
- service discovery.

Not every optional dependency should make the entire service unready.

---

# 31. Graceful Degradation

Example:

```text id="obs027"
AI provider unavailable
```

should not make:

```text id="obs028"
Library module in Knowledge Service
```

unhealthy.

Each dependency's criticality should be modelled correctly.

---

# 32. Service Discovery Monitoring

Eureka should be monitored for:

- registered services;
- unhealthy instances;
- registration churn;
- missing critical services.

---

# 33. Kafka Monitoring

Kafka is a central integration component and requires dedicated monitoring.

Important metrics include:

```text id="obs029"
broker availability
partition health
under-replicated partitions
producer failure rate
consumer lag
consumer processing latency
message throughput
disk utilisation
```

---

# 34. Consumer Lag

Consumer lag is especially important.

Example:

```text id="obs030"
AssessmentMarked
       ↓
Kafka
       ↓
Learner Progress delayed 30 minutes
```

The platform may appear operational while learner progress becomes stale.

---

# 35. Security-Sensitive Consumer Lag

Particular concern applies to:

```text id="obs031"
MembershipEnded
CoachRelationshipEnded
EntitlementRevoked
UserSuspended
```

because consumer lag can temporarily affect access projections.

Alerts should be stricter for these consumers where appropriate.

---

# 36. Kafka Producer Metrics

Each producer should track:

```text id="obs032"
events_generated
events_published
publish_failures
publish_latency
outbox_backlog
```

---

# 37. Kafka Consumer Metrics

Each consumer should track:

```text id="obs033"
events_received
events_processed
processing_failures
processing_latency
retry_count
duplicate_event_count
dead_letter_count
```

---

# 38. Outbox Monitoring

Transactional outbox monitoring should include:

```text id="obs034"
unpublished_event_count
oldest_unpublished_event_age
publish_failure_count
```

A growing outbox may indicate Kafka or publisher failure.

---

# 39. Dead-Letter Monitoring

Dead-letter topics must not become invisible storage.

Monitor:

```text id="obs035"
DLT message count
new DLT messages
oldest unresolved message
event type distribution
consumer failures
```

---

# 40. DLT Alerting

A sudden rise in dead-letter messages should trigger investigation.

Particularly important for:

- Assessment events;
- learner access events;
- entitlement events;
- Laboratory completion events.

---

# 41. PostgreSQL Monitoring

Important database metrics include:

```text id="obs036"
connections
connection pool utilisation
query latency
slow queries
lock waits
deadlocks
transaction failures
disk utilisation
database size
replication state where applicable
```

---

# 42. Schema-Level Awareness

Although the platform initially uses one physical PostgreSQL database, operational analysis should preserve service ownership.

Example:

```text id="obs037"
learning_schema query latency
learning_schema transaction failures
```

This helps identify the responsible service.

---

# 43. Cross-Schema Violation Detection

Where practical, architecture checks should detect prohibited cross-schema access.

Possible mechanisms:

- database permissions;
- query audit;
- code review;
- automated tests.

---

# 44. Database Capacity

Monitor growth of major tables such as:

- learning history;
- assessment responses;
- audit records;
- event outbox;
- AI conversations;
- future laboratory measurements.

---

# 45. Object Storage Monitoring

Monitor:

```text id="obs038"
storage usage
upload failures
download failures
access-denied responses
latency
missing objects
```

---

# 46. Library Storage Metrics

Potential business/operational metrics:

```text id="obs039"
resource_upload_success
resource_download_error
reader_asset_load_failure
```

---

# 47. AI Observability

AI requires specialised monitoring.

Important signals include:

```text id="obs040"
AI request count
AI latency
provider failure rate
input tokens
output tokens
estimated cost
retrieval latency
retrieval failure
grounding status
fallback count
```

---

# 48. AI Quality Monitoring

Operational success is not enough.

AI may technically return `200 OK` but provide a poor educational answer.

Quality monitoring should therefore include:

- learner feedback;
- source grounding;
- incorrect-response reports;
- evaluation benchmarks;
- model-regression tests.

---

# 49. AI Grounding Metrics

Potential metrics:

```text id="obs041"
grounded_response_rate
partially_grounded_rate
ungrounded_rate
empty_retrieval_rate
average_sources_per_response
```

---

# 50. AI Cost Monitoring

Track usage by:

- model;
- feature;
- learner cohort;
- organisation where appropriate;
- task type.

This supports future operational and commercial decisions.

---

# 51. AI Privacy in Observability

Do not routinely put full prompts and responses into shared logging systems.

Where detailed prompt debugging is necessary, it should use:

- controlled environments;
- restricted access;
- explicit retention policy;
- redaction.

---

# 52. Frontend Observability

The Next.js application should monitor:

- JavaScript errors;
- failed route loads;
- API failures;
- rendering failures;
- important performance metrics;
- failed autosave;
- reader crashes;
- future simulation errors.

---

# 53. Client Error Reporting

Client error records should include:

```text id="obs042"
environment
route
browser/device class
correlationId
error type
```

while avoiding unnecessary learner content.

---

# 54. Web Performance

Useful metrics may include:

- page-load time;
- route transition time;
- interaction latency;
- largest-content render time;
- reader rendering time.

The exact frontend metric standard may follow common web-vitals practices.

---

# 55. Low-Connectivity Monitoring

The frontend may track operational signals such as:

```text id="obs043"
failed save due to network
reconnect success
resource retry count
```

to understand whether the platform works effectively under constrained connectivity.

---

# 56. Assessment Monitoring

Assessment-specific operational metrics may include:

```text id="obs044"
assessment_start_failures
submission_failures
autosave_failures
marking_processing_time
result_publication_failures
```

---

# 57. Learning Monitoring

Potential signals:

```text id="obs045"
activity_creation_failures
practice_submission_failures
revision_completion_processing
```

Again, technical monitoring is separate from interpreting learner progress.

---

# 58. Organisation Monitoring

Potential operational metrics:

```text id="obs046"
membership_creation_failures
enrolment_failures
relationship_projection_lag
```

---

# 59. Subscription Monitoring

When commercial infrastructure is eventually implemented, monitor:

```text id="obs047"
entitlement_event_lag
subscription_state_errors
provider_webhook_failures
```

This remains future-phase functionality.

---

# 60. Future Laboratory Observability

The Laboratory will require both application and scientific-runtime monitoring.

Potential metrics include:

```text id="obs048"
experiment_start_count
experiment_load_failure
simulation_initialisation_failure
simulation_processing_latency
experiment_completion_failure
measurement_persistence_failure
```

---

# 61. Simulation Performance

Monitor:

```text id="obs049"
simulation step latency
frame/update latency
server processing time
model execution failures
```

depending on the implementation architecture.

---

# 62. Scientific Model Monitoring

Scientific models should expose operational failures such as:

```text id="obs050"
invalid input
out-of-range variable
model execution error
configuration mismatch
```

An operational error must not silently produce a fake scientific result.

---

# 63. Experiment Version Monitoring

Operational logs should make it possible to determine:

```text id="obs051"
experimentId
experimentVersionId
scientificModelVersionId
```

for a failed attempt.

This is important for reproducibility.

---

# 64. Laboratory AI Monitoring

Future Laboratory AI should separately track:

- explanation failures;
- context mismatch;
- wrong experiment-version retrieval;
- AI assistance blocked by assessment mode.

---

# 65. Metrics Naming

Metrics should use consistent naming.

Conceptually:

```text id="obs052"
<domain>_<component>_<measurement>
```

Examples:

```text id="obs053"
learning_practice_completion_total
assessment_submission_failure_total
ai_request_duration_seconds
kafka_consumer_lag
```

Exact naming should follow selected monitoring tooling conventions.

---

# 66. Labels / Dimensions

Metrics may include dimensions such as:

```text id="obs054"
service
environment
endpoint
status
event_type
consumer_group
```

Avoid high-cardinality labels such as:

```text id="obs055"
learner_id
submission_id
resource_id
```

on general metrics systems.

Those can create excessive operational cost.

---

# 67. High-Cardinality Data

Identifiers belong more naturally in:

- logs;
- traces;
- audit;

rather than metric labels.

---

# 68. Dashboard Architecture

Recommended operational dashboard groups:

```text id="obs056"
Platform Overview
Gateway
Services
Kafka
PostgreSQL
AI
Frontend
Security
Audit
Future Laboratory
```

---

# 69. Platform Overview Dashboard

Should answer:

```text id="obs057"
Is the platform available?
Are requests succeeding?
Is Kafka healthy?
Are databases healthy?
Are critical services available?
```

---

# 70. Service Dashboard

For each service:

```text id="obs058"
Request Rate
Error Rate
Latency
CPU / Memory
Database Health
Kafka Producer Health
Kafka Consumer Health
```

---

# 71. AI Dashboard

Potential:

```text id="obs059"
Requests
Latency
Provider Errors
Retrieval Failures
Grounding Rate
Token Usage
Estimated Cost
```

---

# 72. Learner-Facing Reliability Dashboard

The team should monitor important journeys rather than only individual services.

Examples:

```text id="obs060"
Login
Open Resource
Submit Practice
Submit Assessment
View Progress
Ask AI
```

Future:

```text id="obs061"
Start Experiment
Complete Experiment
```

---

# 73. Synthetic Monitoring

Automated synthetic checks may periodically test key journeys.

Example:

```text id="obs062"
Synthetic User
   ↓
Login
   ↓
Open Library
   ↓
Retrieve Resource
```

This can detect failures before learners report them.

---

# 74. Service-Level Indicators

Potential SLIs include:

```text id="obs063"
availability
request_success_rate
latency
event_processing_delay
```

---

# 75. Service-Level Objectives

SLOs should be introduced when operational expectations are clear.

Example conceptually:

```text id="obs064"
99.x% successful learner-facing requests
```

Exact targets should be set based on real operating requirements.

---

# 76. Error Budgets

When SLOs are formally used, error budgets may help balance:

- reliability work;
- feature development.

This is useful later as platform operations mature.

---

# 77. Alerting Principle

Alerts should indicate conditions requiring human attention.

Avoid alerting on every transient error.

---

# 78. Alert Severity

Conceptual severity levels:

```text id="obs065"
INFO
WARNING
HIGH
CRITICAL
```

---

# 79. Critical Alert Examples

Potential critical alerts:

- authentication unavailable;
- API Gateway unavailable;
- PostgreSQL unavailable;
- Kafka unavailable for extended period;
- assessment submissions failing broadly;
- learner progress consumer stopped;
- security-sensitive access-revocation consumer severely delayed.

---

# 80. High Alert Examples

Potential:

- AI provider unavailable;
- object storage error rate high;
- DLT growth;
- outbox backlog growing;
- database nearing capacity.

AI outage may be high rather than critical because core education should remain available.

---

# 81. Alert Fatigue

Do not create alerts that trigger continuously without actionable response.

An alert should ideally specify:

```text id="obs066"
What is wrong?
What is affected?
How severe is it?
Where should investigation begin?
```

---

# 82. Incident Correlation

A monitoring system should help identify whether several failures share a common cause.

Example:

```text id="obs067"
Learning failures
Assessment failures
Progress failures
```

may all stem from:

```text id="obs068"
PostgreSQL outage
```

---

# 83. Audit Service

Service:

```text id="obs069"
audit-service
```

The Audit Service owns platform audit records.

---

# 84. Audit Purpose

Audit provides accountability for significant actions.

Examples:

```text id="obs070"
Who assigned this role?
Who ended this coaching relationship?
Who published this assessment?
Who changed this entitlement?
Who published this experiment?
```

---

# 85. Audit vs Event Bus

Kafka contains integration events.

Audit stores selected important events/actions as durable accountability records.

Not every Kafka event must become an audit record.

---

# 86. Audit Categories

Potential categories:

```text id="obs071"
SECURITY
IDENTITY
ORGANISATION
CONTENT
ASSESSMENT
ACCESS_CONTROL
SUBSCRIPTION
LABORATORY
ADMINISTRATION
```

---

# 87. Audit Record

Conceptually:

```json id="obs072"
{
  "auditEventId": "AUD-123",
  "eventType": "CoachRelationshipEnded",
  "category": "ACCESS_CONTROL",
  "actorUserId": "U456",
  "targetType": "CoachRelationship",
  "targetId": "CR123",
  "organisationId": null,
  "correlationId": "CORR-1",
  "occurredAt": "...",
  "metadata": {}
}
```

---

# 88. Audit Actor

Audit records should identify the actor where one exists.

Potential actor types:

```text id="obs073"
USER
SYSTEM
SERVICE
EXTERNAL_PROVIDER
```

---

# 89. System-Initiated Audit

Some actions may be automatic.

Example:

```text id="obs074"
Subscription expired automatically
```

Actor:

```text id="obs075"
SYSTEM
```

---

# 90. Audit Target

The target identifies the affected resource.

Examples:

```text id="obs076"
User
Role
Membership
Assessment
Resource
Experiment
Entitlement
```

---

# 91. Audit Metadata

Metadata should contain useful context without unnecessarily duplicating sensitive records.

For example:

```text id="obs077"
previousStatus = ACTIVE
newStatus = ENDED
```

rather than copying the entire entity.

---

# 92. Audit Immutability

Audit records should be append-oriented.

Ordinary business APIs should not permit:

```text id="obs078"
UPDATE historical audit event
DELETE audit event
```

except through tightly controlled retention/administrative procedures.

---

# 93. Audit Access

Audit access should be heavily restricted.

Potential permission:

```text id="obs079"
AUDIT:VIEW
```

Additional scope may be needed.

An Organisation Admin should not necessarily access all platform audit records.

---

# 94. Organisation Audit Scope

An organisation may be permitted to view audit records relevant to:

```text id="obs080"
its own organisation
```

but not unrelated organisations.

---

# 95. Learner Audit Visibility

Learners generally do not need direct access to raw operational audit logs.

User-facing activity history should be designed separately.

---

# 96. Audit Events — Security

Examples:

```text id="obs081"
LoginFailed
UserSuspended
RoleAssigned
RoleRemoved
PermissionChanged
```

---

# 97. Audit Events — Organisation

Examples:

```text id="obs082"
OrganisationCreated
MembershipCreated
MembershipEnded
LearnerEnrolled
EducatorAssigned
CoachRelationshipCreated
CoachRelationshipEnded
```

---

# 98. Audit Events — Content

Examples:

```text id="obs083"
ResourcePublished
ResourceArchived
CurriculumPublished
```

---

# 99. Audit Events — Assessment

Examples:

```text id="obs084"
AssessmentPublished
AssessmentClosed
ResultPublished
GradeOverridden
```

Grade override should be particularly auditable.

---

# 100. Audit Events — Subscription

Future examples:

```text id="obs085"
SubscriptionActivated
EntitlementGranted
EntitlementRevoked
ManualCommercialOverrideCreated
```

---

# 101. Audit Events — Laboratory

Future examples:

```text id="obs086"
ExperimentPublished
ExperimentArchived
ScientificModelValidated
ScientificModelVersionChanged
```

---

# 102. Experiment Attempt vs Audit

Normal learner experiment attempts are not necessarily audit records.

They are Laboratory domain data.

Audit should capture administrative/governance actions rather than duplicate all educational activity.

---

# 103. Assessment Submission vs Audit

Normal submissions remain Assessment records.

Audit may record sensitive administrative modifications, publication or overrides.

---

# 104. Audit Ingestion

Audit Service may consume selected Kafka events.

Example:

```text id="obs087"
CoachRelationshipEnded
      ↓
Kafka
      ↓
Audit Service
```

Some security operations may also generate direct audit entries through controlled infrastructure.

---

# 105. Audit Event Loss

Significant audit actions should be designed for reliable delivery.

Where event-driven, outbox and Kafka reliability patterns should apply.

---

# 106. Audit Retention

Audit records may require longer retention than ordinary logs.

Retention should depend on:

- security;
- legal requirements;
- organisational policies;
- operational need.

Exact periods should be defined separately.

---

# 107. Log Retention

Logs may have shorter retention.

Possible tiers:

```text id="obs088"
Hot Logs
  ↓
Recent operational investigation

Archived Logs
  ↓
Longer-term diagnostics where required
```

Retention should balance cost and privacy.

---

# 108. Metric Retention

Metrics may use downsampling over time.

Example:

```text id="obs089"
High-resolution recent data
      ↓
Lower-resolution historical trends
```

---

# 109. Trace Retention

Full traces can be expensive.

Sampling may be used.

---

# 110. Trace Sampling

Possible strategy:

```text id="obs090"
Normal successful traffic
→ sampled

Errors
→ retain at higher rate

Critical workflows
→ retain at higher rate
```

---

# 111. Do Not Sample Audit

Audit is not probabilistic telemetry.

Important audit records should not be dropped merely because trace sampling is enabled.

---

# 112. Security Monitoring

Monitor patterns such as:

```text id="obs091"
Repeated login failures
Repeated forbidden requests
Rapid role changes
Unexpected entitlement grants
Excessive resource downloads
Suspicious AI scraping
```

---

# 113. Authentication Monitoring

Metrics:

```text id="obs092"
login_success
login_failure
account_lockout
token_refresh_failure
password_reset_attempts
```

---

# 114. Access Denial Monitoring

Track aggregate patterns for:

```text id="obs093"
403 responses
relationship_required
entitlement_required
organisation_scope_violation
```

Avoid high-cardinality per-learner metric labels.

---

# 115. Suspicious Behaviour

Examples requiring investigation may include:

- repeated attempts to access unrelated learners;
- attempts to enumerate resource IDs;
- unusual administrator access patterns;
- sudden bulk downloading.

---

# 116. Privacy Monitoring

Observability infrastructure itself must be governed.

Operators should not automatically have unrestricted access to learner data simply because they can access logs.

---

# 117. Observability Access Control

Access should be role-based.

Examples:

```text id="obs094"
Developer
→ application logs in non-production

Production operator
→ production operational telemetry

Security administrator
→ security logs / audit

Organisation admin
→ no direct infrastructure logs
```

---

# 118. Production Log Access

Production telemetry access should be limited and audited where practical.

---

# 119. Development vs Production Logging

Development may use more verbose diagnostics.

Production should prioritise:

- privacy;
- performance;
- structured useful data.

---

# 120. Test Data

Monitoring environments should use synthetic/test data where possible.

Avoid leaking production learner records into debugging systems.

---

# 121. Environment Labels

Every log/metric/trace should clearly identify:

```text id="obs095"
development
testing
staging
production
```

This prevents confusion during incident analysis.

---

# 122. Service Ownership

Every production service should have a defined owner responsible for:

- dashboards;
- alerts;
- runbooks;
- reliability;
- incident response.

Even in a small team, ownership should be explicit.

---

# 123. Operational Runbooks

Critical alerts should eventually reference runbooks.

Example:

```text id="obs096"
ALERT:
learner-progress consumer lag high

RUNBOOK:
1. Check Kafka group.
2. Check consumer instances.
3. Check DB health.
4. Check DLT.
```

---

# 124. Incident Severity

Operational incidents may be categorised.

Example:

```text id="obs097"
SEV-1
Platform broadly unavailable

SEV-2
Major learner capability unavailable

SEV-3
Partial/degraded feature

SEV-4
Minor issue
```

Exact incident classification may be refined later.

---

# 125. Core Journey Monitoring

Important end-to-end learner journeys should receive special attention.

## Journey 1 — Login

```text id="obs098"
Authenticate
   ↓
Load learner profile
```

## Journey 2 — Read

```text id="obs099"
Find resource
   ↓
Open reader
   ↓
Load content
```

## Journey 3 — Practice

```text id="obs100"
Open practice
   ↓
Submit response
   ↓
Complete attempt
```

## Journey 4 — Assessment

```text id="obs101"
Start
  ↓
Save
  ↓
Submit
```

## Journey 5 — Progress

```text id="obs102"
Evidence event
   ↓
Progress recalculation
   ↓
Learner view
```

---

# 126. AI Journey Monitoring

```text id="obs103"
Ask question
   ↓
Retrieve sources
   ↓
Model call
   ↓
Validate response
   ↓
Return answer
```

Each stage should be separately measurable.

---

# 127. Future Laboratory Journey Monitoring

```text id="obs104"
Load experiment
   ↓
Start attempt
   ↓
Initialize simulation
   ↓
Perform actions
   ↓
Record measurements
   ↓
Complete experiment
   ↓
Publish evidence
```

This helps identify whether a failure occurred in:

- content;
- frontend;
- simulation;
- persistence;
- Kafka;
- Learner Progress.

---

# 128. Event-to-Projection Latency

Important metric:

```text id="obs105"
event occurred
   ↓
projection updated
```

Example:

```text id="obs106"
AssessmentMarked
      ↓
Concept Progress updated
```

Latency should be monitored.

---

# 129. Event-to-Notification Latency

Potential metric:

```text id="obs107"
ResultPublished
   ↓
Learner Notification Created
```

---

# 130. Event-to-AI-Index Latency

For newly published resources:

```text id="obs108"
ResourcePublished
      ↓
Available in AI retrieval
```

should be observable.

---

# 131. Stale AI Index Monitoring

The system should detect cases where:

```text id="obs109"
source updated
but
AI index old
```

Index version/provenance supports this.

---

# 132. Data Quality Monitoring

Some operational monitoring may validate:

- missing concept mappings;
- invalid external references;
- orphaned projections;
- outdated index versions.

These checks should not replace domain validation.

---

# 133. Learner Progress Calculation Monitoring

Track technical outcomes such as:

```text id="obs110"
progress_recalculation_success
progress_recalculation_failure
calculation_duration
```

Do not expose individual mastery values as operational metrics labels.

---

# 134. Monitoring Derived-Data Pipelines

Derived systems include:

```text id="obs111"
Learner Progress
Analytics
AI indexes
Search indexes
```

Their freshness and processing health should be monitored separately from authoritative data.

---

# 135. Data Pipeline Lag

Example:

```text id="obs112"
Authoritative event at 10:00
Analytics updated at 10:03
```

lag:

```text id="obs113"
3 minutes
```

This should be measurable.

---

# 136. Capacity Monitoring

Monitor:

- CPU;
- memory;
- disk;
- database storage;
- Kafka storage;
- object-storage volume;
- AI token usage.

Capacity planning should be based on actual usage trends.

---

# 137. Scaling Signals

Potential triggers for scaling include:

```text id="obs114"
CPU sustained high
request latency rising
Kafka lag growing
AI queue increasing
simulation workload increasing
```

---

# 138. Scaling Must Follow Bottleneck

Do not scale every service because one service is slow.

Observability should identify the real bottleneck.

---

# 139. Analytics Service Monitoring

Track:

```text id="obs115"
event processing rate
analytics freshness
query latency
report generation failure
```

---

# 140. Notification Service Monitoring

Track:

```text id="obs116"
notifications_created
delivery_success
delivery_failure
provider_latency
retry_count
```

---

# 141. Notification Provider Monitoring

If external channels are used:

- email;
- push;
- SMS;

each provider should have separate metrics.

---

# 142. Notification Failure Does Not Roll Back Domain Action

Example:

```text id="obs117"
Assessment marked
      ↓
Notification fails
```

Assessment remains marked.

Monitoring should surface Notification failure separately.

---

# 143. Audit Query Monitoring

Because audit datasets may grow large, monitor:

- query latency;
- storage growth;
- archive jobs.

---

# 144. Audit Storage Separation

As scale grows, Audit may eventually require dedicated storage optimised for append-heavy workloads.

The initial architecture may continue using `audit_schema`.

---

# 145. Observability Tooling

The architecture should support standard observability tooling.

Possible categories include:

```text id="obs118"
Metrics system
Log aggregation
Distributed tracing
Dashboarding
Alert manager
Error tracking
```

Specific products should be selected during deployment design.

---

# 146. OpenTelemetry Direction

Where practical, services should support standard telemetry instrumentation such as OpenTelemetry concepts for:

- traces;
- metrics;
- context propagation.

This reduces vendor lock-in.

---

# 147. Spring Boot Observability

Spring Boot services can expose:

- health;
- metrics;
- traces;

through supported observability libraries.

A consistent platform standard should be established.

---

# 148. Python AI Observability

The Python AI Service should emit telemetry compatible with the broader platform.

It should not become an isolated monitoring system.

---

# 149. Frontend-to-Backend Correlation

Where practical, browser requests should carry the Gateway correlation ID through error reports.

Example:

```text id="obs119"
Learner sees error reference:
CORR-123
```

Support teams can use it to investigate.

---

# 150. User-Friendly Error Reference

Instead of exposing stack traces:

```text id="obs120"
Something went wrong.
Reference: CORR-123
```

may help support.

---

# 151. Alert Example — Assessment Submission Failure

Condition:

```text id="obs121"
submission error rate > threshold
```

Investigation:

```text id="obs122"
Gateway
  ↓
Assessment module in Learning Service
  ↓
PostgreSQL
```

---

# 152. Alert Example — Kafka Progress Lag

Condition:

```text id="obs123"
learner-progress consumer lag rising
```

Impact:

```text id="obs124"
Learner progress becoming stale
```

---

# 153. Alert Example — AI Provider Failure

Condition:

```text id="obs125"
AI provider errors > threshold
```

Impact:

```text id="obs126"
AI assistance unavailable
Core learning remains operational
```

---

# 154. Alert Example — Future Simulation Failure

Condition:

```text id="obs127"
simulation_initialisation_failure spike
```

Impact:

```text id="obs128"
Learners cannot start experiments
```

---

# 155. Alert Example — Entitlement Projection Delay

Future:

```text id="obs129"
EntitlementRevoked event delayed
```

Impact:

```text id="obs130"
Potential stale commercial access
```

---

# 156. Audit Example — Teacher Assignment

```text id="obs131"
Actor:
Organisation Admin

Action:
EducatorAssigned

Target:
Teacher U100

Scope:
Mathematics / Class S3

Timestamp:
...
```

---

# 157. Audit Example — Coach Relationship

```text id="obs132"
Actor:
Learner / Admin

Action:
CoachRelationshipEnded

Target:
CR123

Timestamp:
...
```

---

# 158. Audit Example — Assessment Override

```text id="obs133"
Actor:
Authorised Teacher

Action:
AssessmentResultOverridden

Previous Score:
72

New Score:
78

Reason:
Marking correction
```

This should be highly traceable.

---

# 159. Audit Example — Experiment Publication

Future:

```text id="obs134"
Actor:
Scientific Reviewer / Publisher

Action:
ExperimentPublished

Experiment:
EXP123

Version:
V4
```

---

# 160. Privacy Invariant

Observability systems must not become:

> **A second uncontrolled educational database.**

Logs should not duplicate all business data.

Metrics should not contain personal identifiers unnecessarily.

Traces should not capture full sensitive payloads by default.

---

# 161. Audit Invariant

Audit must contain enough information for accountability but should still minimise unnecessary sensitive content.

---

# 162. Operational Data vs Educational Data

This distinction must remain clear.

```text id="obs135"
Operational Telemetry
   ≠
Learner Evidence
```

For example:

```text id="obs136"
API request took 300ms
```

has no educational meaning.

---

# 163. Analytics vs Monitoring

Product analytics and operational monitoring are different.

Example:

```text id="obs137"
Operational:
Resource endpoint error rate

Product:
Number of learners opening resources
```

Neither automatically represents learning mastery.

---

# 164. Audit vs Learner History

Learner-facing learning history should not simply expose raw audit records.

A learner activity timeline is a product capability.

Audit is an accountability capability.

---

# 165. Environment Strategy

Observability should be available across:

```text id="obs138"
Development
Testing
Staging
Production
```

with increasing operational rigor.

---

# 166. Development

Focus on:

- local logs;
- debugging;
- developer metrics;
- trace testing.

---

# 167. Testing

Focus on:

- integration diagnostics;
- Kafka flows;
- automated tests;
- error detection.

---

# 168. Staging

Should resemble production observability sufficiently to test:

- alerts;
- dashboards;
- traces;
- deployment health.

---

# 169. Production

Requires:

- structured logging;
- metrics;
- alerting;
- controlled access;
- incident diagnostics;
- audit.

---

# 170. Observability Architecture

Conceptually:

```text id="obs139"
                   PLATFORM COMPONENTS
                          │
       ┌──────────────────┼───────────────────┐
       ▼                  ▼                   ▼
      Logs              Metrics             Traces
       │                  │                   │
       └──────────────────┼───────────────────┘
                          ▼
                Observability Platform
                          │
            ┌─────────────┼─────────────┐
            ▼             ▼             ▼
        Dashboards      Alerts       Investigation
```

Audit runs alongside:

```text id="obs140"
Domain / Security Events
          ↓
      Audit Service
          ↓
      audit_schema
```

---

# 171. Kafka Observability Architecture

```text id="obs141"
Service Transaction
       ↓
Outbox
       ↓
Publisher
       ↓
Kafka
       ↓
Consumer
       ↓
Projection
```

Observe each stage:

```text id="obs142"
Outbox age
Publish success
Kafka availability
Consumer lag
Consumer errors
Projection freshness
```

---

# 172. AI Observability Architecture

```text id="obs143"
AI Request
   ↓
Context Assembly
   ↓
Retrieval
   ↓
Model Call
   ↓
Validation
   ↓
Response
```

Measure each step separately.

---

# 173. Future Laboratory Observability Architecture

```text id="obs144"
Experiment Start
      ↓
Asset Load
      ↓
Simulation Init
      ↓
Scientific Model
      ↓
Learner Interaction
      ↓
Persist Attempt
      ↓
ExperimentCompleted
      ↓
Kafka
      ↓
Learner Progress
```

Each boundary should be observable.

---

# 174. Architectural Invariants

The following must remain true:

1. Every major service produces useful operational telemetry.
2. Requests use correlation identifiers.
3. Kafka events retain event and correlation IDs.
4. Logs do not expose secrets.
5. Sensitive learner content is minimised in telemetry.
6. Metrics avoid unnecessary high-cardinality identifiers.
7. Consumer lag is monitored.
8. Outbox backlog is monitored.
9. Dead-letter messages are visible and actionable.
10. AI monitoring covers both technical and grounding quality.
11. AI failure does not make core learning appear fully unavailable.
12. Audit is distinct from ordinary logs.
13. Audit records are append-oriented.
14. Significant role/access/governance changes are auditable.
15. Technical monitoring is not treated as learner evidence.
16. Analytics is not monitoring.
17. Production observability access is controlled.
18. Database, Kafka and object storage are monitored independently.
19. Future Laboratory exposes experiment and simulation telemetry.
20. Scientific model failures never silently become valid outcomes.

---

# 175. Final Observability Principle

The platform should be able to move from:

```text id="obs145"
"A learner says something is not working."
```

to:

```text id="obs146"
Which request?
Which service?
Which event?
Which dependency?
Which error?
Which user context?
What was the impact?
```

without exposing unnecessary private learner information.

The operational model is:

```text id="obs147"
Observe
   ↓
Detect
   ↓
Understand
   ↓
Respond
   ↓
Recover
   ↓
Learn
```

The audit model is:

```text id="obs148"
Important Action
      ↓
Actor
      ↓
Target
      ↓
Context
      ↓
Timestamp
      ↓
Durable Audit Record
```

The final rule is:

> **Instrument every important boundary, correlate distributed work, monitor asynchronous lag, protect learner privacy inside telemetry, distinguish operational signals from educational evidence, and preserve an auditable trail for significant security and governance actions.**
