param(
    [Parameter(Mandatory = $true)][Guid[]]$LearnerIds,
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^[A-Za-z0-9._-]{1,100}$')][string]$RecoveryReference,
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^[A-Za-z0-9_+/-]{1,64}$')][string]$SourceTimeZone,
    [switch]$Execute
)

# Operator recovery after investigating retained events and missing projections; never startup backfill.
# Only the owning Learner schema is read/written, using its actual restricted runtime principal.
# Preview executes all database guards and rolls back. No identities or credentials are printed.
$ErrorActionPreference = 'Stop'
$repository = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$ids = @($LearnerIds | Sort-Object -Unique)
if ($ids.Count -lt 1 -or $ids.Count -gt 100 -or $ids -contains [Guid]::Empty) {
    throw 'Select between 1 and 100 nonempty learner IDs from an investigated recovery case.'
}
$container = & docker compose --project-directory $repository ps -q learner-service
if ($LASTEXITCODE -ne 0 -or -not $container) { throw 'Learner runtime unavailable.' }
$metadata = (& docker inspect $container | ConvertFrom-Json)[0]
if ($metadata.State.Health.Status -ne 'healthy') { throw 'Learner runtime unhealthy.' }
$role = @($metadata.Config.Env | Where-Object { $_.StartsWith('DB_USER=') })
$secret = @($metadata.Config.Env | Where-Object { $_.StartsWith('DB_PASS=') })
if ($role.Count -ne 1 -or $role[0] -ne 'DB_USER=learner_service_db_user' -or $secret.Count -ne 1) {
    throw 'Learner restricted runtime principal configuration differs.'
}
$password = $secret[0].Substring(8)
if (-not $password -or $password -match "[`r`n]") { throw 'Invalid runtime credential format.' }
$literals = ($ids | ForEach-Object { "'" + $_.ToString('D') + "'::uuid" }) -join ','
$sql = @'
BEGIN;
SET LOCAL lock_timeout = '5s';
SET LOCAL statement_timeout = '15s';
SET LOCAL TIME ZONE 'UTC';
DO $recovery$
BEGIN
    IF current_user <> 'learner_service_db_user' THEN
        RAISE EXCEPTION 'Restricted Learner principal required';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_timezone_names WHERE name = '__TIMEZONE__') THEN
        RAISE EXCEPTION 'Unknown source timestamp timezone';
    END IF;
    -- Lock a stable order before checking outbox state, serialising overlapping recoveries.
    PERFORM id FROM learner_schema.learners WHERE id IN (__IDS__) ORDER BY id FOR UPDATE;
    IF (SELECT count(*) FROM learner_schema.learners WHERE id IN (__IDS__)) <> __COUNT__ THEN
        RAISE EXCEPTION 'A requested learner does not exist; entire recovery rejected';
    END IF;
    IF EXISTS (SELECT 1 FROM learner_schema.learners WHERE id IN (__IDS__)
               AND (status <> 'ACTIVE' OR created_at IS NULL OR user_id IS NULL)) THEN
        RAISE EXCEPTION 'Selected learner is not eligible; investigate lifecycle before recovery';
    END IF;
END;
$recovery$;
WITH candidates AS (
    SELECT l.id, l.user_id, gen_random_uuid() AS event_id,
           to_char((l.created_at AT TIME ZONE '__TIMEZONE__') AT TIME ZONE 'UTC',
                   'YYYY-MM-DD"T"HH24:MI:SS.US"Z"') AS created_at
    FROM learner_schema.learners l
    WHERE l.id IN (__IDS__)
      AND NOT EXISTS (
          SELECT 1 FROM learner_schema.outbox_events o
          WHERE o.partition_key = l.id::text
            AND o.event_type IN ('LearnerCreated', 'LearnerCreatedEvent')
      )
), inserted AS (
    INSERT INTO learner_schema.outbox_events(event_id, topic, partition_key, event_type, envelope)
    SELECT event_id, 'education.learner.events', id::text, 'LearnerCreated',
        jsonb_build_object(
            'eventId', event_id, 'eventType', 'LearnerCreated', 'eventVersion', 1,
            'occurredAt', created_at, 'producer', 'learner-service',
            'correlationId', '__REFERENCE__', 'aggregateType', 'Learner', 'aggregateId', id,
            'payload', jsonb_build_object('learnerId', id, 'userId', user_id, 'createdAt', created_at))
    FROM candidates
    RETURNING id
)
SELECT json_build_object('selected', __COUNT__, 'queued', count(*), 'committed', __COMMITTED__)
FROM inserted;
__FINISH__;
'@
$sql = $sql.Replace('__IDS__', $literals).Replace('__COUNT__', [string]$ids.Count)
$sql = $sql.Replace('__REFERENCE__', $RecoveryReference)
$sql = $sql.Replace('__TIMEZONE__', $SourceTimeZone)
if ($Execute) { $sql = $sql.Replace('__COMMITTED__', 'true').Replace('__FINISH__', 'COMMIT') }
else { $sql = $sql.Replace('__COMMITTED__', 'false').Replace('__FINISH__', 'ROLLBACK') }
$command = 'IFS= read -r PGPASSWORD; export PGPASSWORD; exec psql -h 127.0.0.1 ' +
    '-U learner_service_db_user -d education_platform_db -X -qAt --set=ON_ERROR_STOP=1 --set=VERBOSITY=terse'
try {
    $ErrorActionPreference = 'Continue'
    $output = @($password, $sql) | & docker compose --project-directory $repository exec -T `
        postgres /bin/sh -c $command 2>&1
    $databaseExit = $LASTEXITCODE
} finally {
    $ErrorActionPreference = 'Stop'
    $password = $null
    $secret = $null
    $metadata = $null
}
if ($databaseExit -ne 0) {
    throw 'Recovery failed and rolled back. Check selected profile existence/lifecycle and database availability.'
}
$result = ($output | ForEach-Object { $_.ToString() }) -join "`n"
$result | ConvertFrom-Json | ConvertTo-Json -Compress
