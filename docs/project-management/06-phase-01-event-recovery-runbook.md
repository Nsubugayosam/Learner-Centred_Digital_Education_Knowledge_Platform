# Phase 1 Learner Event Recovery

Applies to `LearnerCreated` publication by Learner and identity projections by Library and Learning.
Implements SR-INT-002/005/006/007/008/010 and the applicable SR-OBS-001 correlation flow.
This is the approved outbox/retry/DLT design, not a new service or architectural alternative.

## Contract and compatibility

New events use `eventType: "LearnerCreated"`, integer `eventVersion: 1`, and the documented
event ID, occurrence time, producer, correlation, aggregate and payload fields. Kafka key is
the learner ID. The outbox retains the serialized body and event ID across publication retries.
Request correlation and W3C trace context survive the asynchronous handoff.

Library also reads retained `LearnerCreatedEvent` bodies with string version `"1.0"`; missing
version is accepted for the previous unversioned legacy fixtures. This exception applies only
to the legacy type. New type metadata and versions are validated. Unknown business event types
are ignored. Recognized event headers must agree with the body. Headerless replay reads the
body's type. Removing legacy compatibility needs an inventory of retained events and replay needs.

## Delivery and recovery

- A profile and its outbox row commit or roll back together. No network send occurs in that
  command transaction. Existing profiles are not backfilled automatically, since the prior
  publisher's delivery state cannot be inferred. Investigate a missing historical projection
  before deliberately replaying or reconstructing a creation fact.
- The scheduler invokes a separate transactional publisher for each row. `FOR UPDATE SKIP
  LOCKED` prevents concurrent workers from claiming the same pending row. Earlier committed,
  pending events for the same key block later eligible rows for that key.
- The producer waits for acknowledgement; only then is the row marked `PUBLISHED`. Failure
  leaves `PENDING`, increments the retry count, and delays another attempt (1 second initially,
  capped at 60 seconds). Publication retries continue until delivery; pending intent is retained.
- Broker acknowledgement followed by database rollback can send the same event twice. This
  is at least once delivery. `PUBLISHED` means broker acknowledgement, not consumer completion.
- Library inserts its own projection atomically using its unique user ID. A matching duplicate
  is harmless; another learner ID for that user is rejected without replacing the identity.
  This natural domain constraint provides idempotency for this creation-only projection.
- Transient consumer failures receive two retries with a one-second interval. Invalid contracts
  and identity conflicts go directly to the DLT. Consumer offsets advance only after projection
  commit or confirmed DLT publication. A failed DLT send throws and leaves the source for retry.
- `education.learner.events.dlt` is infrastructure-owned, with three partitions matching the
  local source topic and replication factor one. Application auto-creation remains disabled.
  Dead letters retain original data plus original topic/partition/offset, event metadata when
  readable, failure class, failure time, consumer name and retry count. Exception messages and
  stack traces are not added as DLT headers. DLT data still needs access controls and retention
  appropriate to the original data; it is not a public diagnostic feed.

No new dependency or database outside Learner's existing schema is introduced. No cross-schema
join or foreign key is used. Authentication's inherited publisher is outside this bounded change.

## Diagnostics

Run from the repository root:

```powershell
docker compose exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group library-service-group
docker compose exec -T kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9092 --describe --topic education.learner.events.dlt
docker compose exec -T postgres psql -U postgres -d education_platform_db -c "SELECT status, count(*), max(retry_count) FROM learner_schema.outbox_events GROUP BY status;"
```

The SQL above is an operator diagnostic using the existing local administrative account, not
application integration. Per-service permission isolation is separately tracked by RISK-016.
Avoid exporting payloads, user IDs or credentials into logs or shared reports.

Metrics: `learner.outbox.pending`, `learner.outbox.publication.failures`,
`learner.outbox.publication.successes`, `library.learner.events.delivery.failures`,
`library.learner.events.dead.letter.recoveries`, and `library.learner.events.dead.letter.failures`.
They carry no learner labels. Compare pending counts, group lag and DLT offsets: zero source lag
alone does not prove projection success if events were recovered to the DLT.

Published-outbox cleanup, production alerting, and a secured replay operator interface are not
implemented by this increment. Do not delete pending rows or reset consumer-group offsets as a
shortcut. Operational maturity remains on the documented roadmap.

## Controlled replay

Investigate the failure and fix its cause first. Select only the affected dead-letter records;
retain their identities and legitimate payloads. Check the source contract before correcting a
malformed record. An unsupported version must not be relabelled merely to bypass validation.
For an already valid creation record after a transient outage, publish its reviewed JSON body
back to `education.learner.events`, using its learner aggregate ID as key. Matching duplicates
are safe. For a corrected invalid fixture, preserve event ID and document the correction.

Example for a reviewed local JSON file (do not capture sensitive payloads in shell output):

```powershell
$event = Get-Content -LiteralPath ./reviewed-learner-event.json -Raw | ConvertFrom-Json
'{0}|{1}' -f $event.aggregateId, ($event | ConvertTo-Json -Depth 10 -Compress) |
  docker compose exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server kafka:9092 --topic education.learner.events --property parse.key=true --property 'key.separator=|'
```

Confirm the intended Library projection and committed source offset afterwards. Keep the DLT
record for investigation according to the deployment's retention policy. Never replay the entire
DLT blindly or overwrite an existing user-to-learner mapping.

## Verification commands

### Investigated historical profiles without an outbox creation fact

The Phase 2 bootstrap found three ACTIVE profiles from 2026-10-02 with Authentication accounts,
no Learner outbox rows and no Learning projection after its consumer reached zero lag. This is
an observed local historical gap, not evidence that ordinary new-profile publication is broken.
Compare source and consumer inventories in operator memory using separate owning-schema queries;
do not add application cross-schema SQL or directly insert consumer projections.

Use `scripts/operations/recover-learner-created.ps1` only after checking retained source events,
DLT records, identity conflicts and existing outbox intent for the explicitly selected profiles.
An existing creation outbox row is skipped: inspect/replay that original fact instead. Missing or
non-ACTIVE selected profiles reject the whole batch. The command defaults to a transaction rollback;
`-Execute` persists intent in Learner's outbox. Normal publication and idempotent consumers perform
delivery. It uses only the actual restricted Learner principal, locks selected profiles in stable
order, emits aggregate counts only and preserves all profile fields and existing outbox records.

```powershell
# Supply only UUIDs investigated in this recovery case; never an automatic all-profile sweep.
# SourceTimeZone must describe the original timezone of Learner's timestamp-without-zone values.
& ./scripts/operations/recover-learner-created.ps1 -LearnerIds $investigatedIds `
    -RecoveryReference CHG-015-historical-profiles -SourceTimeZone UTC
# After reviewing the rolled-back preview, run the same selection with -Execute.
```

For this local UTC-container dataset, the persisted creation time becomes both payload createdAt
and envelope occurredAt. The new outbox creation/publication times and recovery correlation ID
identify reconstruction separately; the event does not claim the profile was created today.
Verify publication, consumer projection equality and DLT/lag after execution. A successful outbox
insert alone does not verify recovery. Keep IDs and credentials out of shared reports.

```powershell
# Run in each service directory; Docker is required for zero skipped integration tests.
mvn -B -ntp verify

# From the repository root; deliberately exercises a brief outage of the local Kafka broker.
& ./scripts/verification/phase-01-event-reliability.ps1 -ExerciseBrokerOutage
```

The local script creates disposable test data, temporarily applies password-only authentication
through an ignored Compose override, and restores the normal Authentication configuration in
`finally`. It verifies persisted metadata, outage recovery, duplicate projection, Jaeger context,
and the existing reader-state/bookmark API journey. It retains named volumes and does not print
tokens or passwords. It requires the existing Mathematics/Algebra resource mapping documented
in the Phase 1 note. It does not verify a browser reader or the full phase exit criteria.
