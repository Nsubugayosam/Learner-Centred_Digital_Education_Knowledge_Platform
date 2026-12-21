param()

$ErrorActionPreference = 'Stop'
$repository = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$services = @(
    @{ Service = 'authentication-service'; Role = 'authentication_service_db_user'; Schema = 'identity_schema' },
    @{ Service = 'learner-service'; Role = 'learner_service_db_user'; Schema = 'learner_schema' },
    @{ Service = 'knowledge-service'; Role = 'knowledge_service_db_user'; Schema = 'knowledge_schema' },
    @{ Service = 'learning-service'; Role = 'learning_service_db_user'; Schema = 'learning_schema' },
    @{ Service = 'learner-progress-service'; Role = 'learner_progress_service_db_user'; Schema = 'learner_progress_schema' },
    @{ Service = 'organisation-service'; Role = 'organisation_service_db_user'; Schema = 'organisation_schema' },
    @{ Service = 'notification-service'; Role = 'notification_service_db_user'; Schema = 'notification_schema' },
    @{ Service = 'audit-service'; Role = 'audit_service_db_user'; Schema = 'audit_schema' },
    @{ Service = 'analytics-service'; Role = 'analytics_service_db_user'; Schema = 'analytics_schema' },
    @{ Service = 'laboratory-service'; Role = 'laboratory_service_db_user'; Schema = 'laboratory_schema' }
)

# Uses the actual runtime credentials privately. TCP psql requires password authentication;
# passwords travel on stdin, never in command arguments/output. All probe mutations roll back.
function Invoke-RoleSql {
    param([string]$Role, [string]$Password, [string]$Sql)
    if ($Password -match "[`r`n]") { throw 'Probe passwords must be single-line values.' }
    $command = "IFS= read -r PGPASSWORD; export PGPASSWORD; exec psql -h 127.0.0.1 -U $Role " +
        '-d education_platform_db -X -qAt --set=ON_ERROR_STOP=1 --set=VERBOSITY=sqlstate'
    $previousPreference = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $output = @($Password, $Sql) | & docker compose --project-directory $repository exec -T `
            postgres /bin/sh -c $command 2>&1
        $exitCode = $LASTEXITCODE
    } finally { $ErrorActionPreference = $previousPreference }
    return [pscustomobject]@{ Exit = $exitCode; Text = ($output | ForEach-Object { $_.ToString() }) -join "`n" }
}

function Assert-Denied {
    param($Service, [string]$Sql, [string]$Step)
    $result = Invoke-RoleSql $Service.Role $Service.Password $Sql
    if ($result.Exit -ne 3 -or $result.Text -notmatch '42501') {
        throw "$($Service.Service): $Step was not denied with insufficient-privilege SQLSTATE."
    }
}

foreach ($service in $services) {
    $containerId = & docker compose --project-directory $repository ps -q $service.Service
    if ($LASTEXITCODE -ne 0 -or -not $containerId) { throw "Runtime container unavailable: $($service.Service)" }
    $metadata = (& docker inspect $containerId | ConvertFrom-Json)[0]
    if ($metadata.State.Health.Status -ne 'healthy') { throw "Runtime unhealthy: $($service.Service)" }
    $environment = @($metadata.Config.Env)
    $runtimeRole = ($environment | Where-Object { $_.StartsWith('DB_USER=') }).Substring(8)
    $service.Password = ($environment | Where-Object { $_.StartsWith('DB_PASS=') }).Substring(8)
    if ($runtimeRole -ne $service.Role -or -not $service.Password) {
        throw "Runtime principal configuration mismatch: $($service.Service)"
    }
}

foreach ($service in $services) {
    $table = '__permission_probe_' + [guid]::NewGuid().ToString('N')
    $schema = $service.Schema
    $history = if ($schema -eq 'knowledge_schema') { 'flyway_curriculum_history' } else { 'flyway_schema_history' }
    $sql = @"
SELECT 'login=' || current_user;
SELECT 'elevated=' || (rolsuper OR rolcreatedb OR rolcreaterole OR rolreplication OR rolbypassrls OR rolinherit)::text
  FROM pg_roles WHERE rolname = current_user;
SELECT 'memberships=' || count(*) FROM pg_auth_members WHERE member = (SELECT oid FROM pg_roles WHERE rolname = current_user);
SELECT 'failed_migrations=' || count(*) FROM $schema.$history WHERE NOT success;
BEGIN;
CREATE TABLE $schema.$table (id BIGSERIAL PRIMARY KEY, marker TEXT);
INSERT INTO $schema.$table(marker) VALUES ('own');
UPDATE $schema.$table SET marker = 'updated' WHERE id = 1;
SELECT 'own_crud=' || count(*) FROM $schema.$table WHERE id = 1 AND marker = 'updated';
DELETE FROM $schema.$table WHERE id = 1;
SELECT 'own_delete=' || count(*) FROM $schema.$table;
ROLLBACK;
"@
    $own = Invoke-RoleSql $service.Role $service.Password $sql
    foreach ($expected in @("login=$($service.Role)", 'elevated=false', 'memberships=0',
                            'failed_migrations=0', 'own_crud=1', 'own_delete=0')) {
        if ($own.Exit -ne 0 -or $own.Text -notmatch [regex]::Escape($expected)) {
            throw "Own-schema credential/CRUD verification failed: $($service.Service)"
        }
    }
    Write-Output "PASS $($service.Service): authenticated own-schema CRUD/sequence; no elevated authority or role memberships"
    foreach ($other in $services) {
        if ($other.Role -eq $service.Role) { continue }
        $otherHistory = if ($other.Schema -eq 'knowledge_schema') { 'flyway_curriculum_history' } else { 'flyway_schema_history' }
        Assert-Denied $service "SELECT 1 FROM $($other.Schema).$otherHistory LIMIT 1;" "read $($other.Schema)"
        Assert-Denied $service "UPDATE $($other.Schema).$otherHistory SET success = false WHERE false;" "write $($other.Schema)"
        Assert-Denied $service "BEGIN; CREATE TABLE $($other.Schema).$table (id INTEGER); ROLLBACK;" "DDL $($other.Schema)"
        Assert-Denied $service "SET ROLE $($other.Role);" "role switch to $($other.Role)"
    }
    Assert-Denied $service "BEGIN; CREATE TABLE public.$table (id INTEGER); ROLLBACK;" 'public-schema DDL'
    Assert-Denied $service "BEGIN; CREATE SCHEMA $table; ROLLBACK;" 'database-wide schema creation'
    Assert-Denied $service 'SET ROLE postgres;' 'administrator role escalation'
    Write-Output "PASS $($service.Service): other-schema reads/writes/DDL, public/schema creation and role escalation denied (42501)"
}
Write-Output 'PASS all runtime database principals enforce the tested schema boundaries; probes rolled back'
# The final psql denial intentionally exits 3. Do not leak that expected native status to callers.
exit 0
