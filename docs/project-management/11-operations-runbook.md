# Operations Runbook (Phase 7)

For whoever is running the platform. Extends the Phase 1 event recovery runbook to every service.

## Daily check

```text
node scripts/verification/platform-ops-check.cjs
```

Read-only; prints counts, never event contents. Exit 0 means healthy. It reports service health,
Kafka consumer lag, dead-letter counts, outbox rows unpublished after 5 minutes, and whether Learner
Progress and Learning agree on relationships (RISK-025). The optional argument is the allowed lag.

Traces: Jaeger at http://127.0.0.1:16686 (all services report). Use a request's correlation id to
follow it from Gateway through Kafka to its consumer. Run
`scripts/verification/database-schema-isolation.ps1` after any provisioning change.

## What the signals mean

| Signal | Likely meaning | First action |
|---|---|---|
| Consumer lag rising | A consumer is stopped or slow, so that service's view is stale. For Learner Progress or Learning this delays revocation of educator access | Check that service's health and logs; restart it. Lag clears by itself |
| Outbox rows stuck | Kafka unreachable, or a publisher failing | Check Kafka health; rows publish when it returns, nothing is lost |
| Dead-letter count grows | A fact was invalid, or a consumer kept failing | Investigate before replaying (below) |
| Projection counts differ | A relationship fact was dead-lettered in one service | Compare the two consumers' dead letters; treat as access-affecting |
| 503 with `Retry-After` from the Gateway | Authentication unreachable. Requests fail closed | Check authentication-service |

Known baseline on the local stack: older test facts sit in the learner and organisation dead-letter
topics, and coaching counts differ because those facts predate the CHG-043 contract fix. The laboratory
dead-letter topic holds one record from 2026-11-05 (learner-progress-service rejected an
`ExperimentEvidenceRecorded` v1 event with `InvalidEvidenceEventException`, original offset 0 on the first
day Phase 8 evidence was wired). It is probably a development-time contract mismatch; the body was not read,
so the cause is unconfirmed. Any new record in that topic needs investigating.

## Connection budget

PostgreSQL allows 97 ordinary connections. The budget is 10 Java services x 8 + ai-service 5 = 85
(CHG-062). The daily check fails above 80% in use. If a service logs "remaining connection slots are
reserved", every service is at risk: run the check, then find the largest user in `pg_stat_activity`.
Recheck the budget before adding a service.

## Dead-letter investigation and replay

Dead letters carry headers: `consumer`, `failureReason`, `failedAt`, `retryCount`, `eventId`,
`eventType`. Their bodies can contain learner identifiers, so read them only for a specific
investigation and do not paste them into tickets.

1. Identify the consumer and reason from the headers.
2. Fix the cause first. `Invalid...EventException` means a contract problem: replaying unchanged
   will fail again.
3. Replay by republishing the original record to its source topic. Consumers are idempotent by
   event id, so other services ignore a repeat. **Exception:** notification-service would treat a
   replayed fact it has not seen as new; its source-event check only prevents a second notification
   for one it already handled.
4. Run the daily check again and confirm the count of affected rows.

Revocation facts (`MembershipEnded`, `CoachRelationshipEnded`) come first: a stuck one leaves an
educator with access they should have lost.

## Rebuilding derived services

- **analytics-service:** safe. Clear its derived tables and reset its consumer group to the earliest
  offset; replay rebuilds it.
- **notification-service:** the learning consumer starts at the latest offset, so a rebuilt service
  sends nothing old (event design 58). History is not recreated.
- **audit-service:** never rebuild casually. It is append-only by design and the database refuses
  changes; retention needs a separately reviewed procedure.

## Scheduled checking (RISK-025, CHG-069)

```text
node scripts/verification/platform-ops-check.cjs --watch=15
```

Repeats the check every 15 minutes and appends one line per failing run to
`scripts/verification/target/ops-alerts.log`. Read that file, or point an external monitor at it. It pages
no one. A dead-letter topic counts as a problem only when it **grows** between two runs (the first run just
records a baseline in `target/ops-dlt-baseline.json`), so the old test facts do not raise it every time.
Delete the baseline file to start again.

## Not in place yet

Paging: nothing sends a message to a person. No
Prometheus or Grafana is deployed (AGENTS.md 80: added only when a pilot needs it). Services do expose
`/actuator/prometheus` for `SYSTEM_CONFIG:VIEW`. Hint-counter and notification retention are undefined.
