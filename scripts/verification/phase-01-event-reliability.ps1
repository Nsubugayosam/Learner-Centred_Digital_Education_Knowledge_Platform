param(
    [string]$GatewayUrl = 'http://localhost:8080',
    [switch]$ExerciseBrokerOutage
)

$ErrorActionPreference = 'Stop'
if (([uri]$GatewayUrl).Host -notin @('localhost', '127.0.0.1')) {
    throw 'This verification script is restricted to the local Compose environment.'
}
$repository = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$overridePath = Join-Path $repository 'learner-service/target/event-verification-compose.yml'
$authenticationChanged = $false
$brokerStopped = $false

function Invoke-LocalDocker {
    param([string[]]$DockerArguments)
    $pipelineLines = @($input)
    $previousPreference = $ErrorActionPreference
    try {
        # Compose uses stderr for normal progress. Windows PowerShell must not interpret that
        # stream as a terminating failure; each caller checks the actual native exit code.
        $ErrorActionPreference = 'Continue'
        if ($pipelineLines.Count -gt 0) {
            $nativeOutput = $pipelineLines | & docker @DockerArguments 2>&1
        } else {
            $nativeOutput = & docker @DockerArguments 2>&1
        }
        $script:LASTEXITCODE = $LASTEXITCODE
        # Keep native progress/failure text readable rather than rendering PowerShell error
        # metadata around it. The actual exit status remains available to the caller.
        $nativeOutput | ForEach-Object { $_.ToString() }
    } finally {
        $ErrorActionPreference = $previousPreference
    }
}

function Invoke-VerificationApi {
    param([string]$Method, [string]$Path, [hashtable]$Headers = @{}, $Body = $null)
    $request = @{
        Uri = "$GatewayUrl$Path"; Method = $Method; Headers = $Headers
        UseBasicParsing = $true; TimeoutSec = 20
    }
    if ($null -ne $Body) {
        $request.ContentType = 'application/json'
        $request.Body = $Body | ConvertTo-Json -Depth 8 -Compress
    }
    try {
        $response = Invoke-WebRequest @request
    } catch {
        $status = if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 'connection failure' }
        throw "Verification API failed: $Method $Path ($status)"
    }
    return $response.Content | ConvertFrom-Json
}

function Invoke-VerificationSql {
    param([string]$Sql)
    $result = Invoke-LocalDocker -DockerArguments @('compose', 'exec', '-T', 'postgres',
        'psql', '-U', 'postgres', '-d', 'education_platform_db', '-At', '-c', $Sql)
    if ($LASTEXITCODE -ne 0) { throw 'Verification SQL failed.' }
    return ($result -join "`n").Trim()
}

function Wait-Verification {
    param([scriptblock]$Check, [string]$Step, [int]$TimeoutSeconds = 90)
    $deadline = [DateTime]::UtcNow.AddSeconds($TimeoutSeconds)
    do {
        if (& $Check) { Write-Output "PASS $Step"; return }
        Start-Sleep -Seconds 1
    } while ([DateTime]::UtcNow -lt $deadline)
    throw "Timed out: $Step"
}

function Get-Outbox {
    return (Invoke-VerificationSql @"
SELECT json_build_object('envelope', envelope, 'status', status,
  'retryCount', retry_count, 'traceparent', traceparent)::text
FROM learner_schema.outbox_events WHERE partition_key = '$learnerId';
"@) | ConvertFrom-Json
}

Push-Location $repository
try {
    if (-not (Test-Path (Split-Path $overridePath))) {
        New-Item -ItemType Directory -Path (Split-Path $overridePath) | Out-Null
    }
    # Isolated verification override; normal Compose and application defaults are unchanged.
    @'
services:
  authentication-service:
    environment:
      ENABLE_2FA_AUTH: "false"
'@ | Set-Content -LiteralPath $overridePath -Encoding ascii
    $authenticationChanged = $true
    Invoke-LocalDocker -DockerArguments @('compose', '-f', 'docker-compose.yml', '-f', $overridePath,
        'up', '-d', '--no-deps', 'authentication-service')
    if ($LASTEXITCODE -ne 0) { throw 'Could not start isolated authentication verification.' }
    Wait-Verification {
        $state = Invoke-LocalDocker -DockerArguments @('inspect', '--format',
            '{{.State.Health.Status}}', 'education-platform-auth') 2>$null
        return $LASTEXITCODE -eq 0 -and $state -eq 'healthy'
    } 'isolated local authentication healthy'
    Wait-Verification {
        try {
            $null = Invoke-WebRequest -Uri "$GatewayUrl/api/v1/auth/v3/api-docs" -UseBasicParsing -TimeoutSec 5
            return $false
        } catch {
            # The auth-service Gateway route is public; Authentication itself protects its docs.
            # Its expected 401 confirms backend reachability without a write or policy change.
            return $null -ne $_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 401
        }
    } 'Gateway routes to the recreated Authentication service'

    # Test credentials remain in process memory; no token, password, or response body is printed.
    $suffix = [guid]::NewGuid().ToString('N')
    $email = "event-reliability-$suffix@example.test"
    $password = 'Reliability9!' + [guid]::NewGuid().ToString('N')
    $null = Invoke-VerificationApi POST '/api/v1/auth/public/signup' @{} @{
        firstName = 'Event'; lastName = 'Verification'; email = $email
        mobileNumber = '+256700000001'; password = $password; confirmPassword = $password
    }
    $login = Invoke-VerificationApi POST '/api/v1/auth/login' @{} @{ email = $email; password = $password }
    if (-not $login.token) { throw 'Isolated password-only login did not return a token.' }
    $traceId = [guid]::NewGuid().ToString('N')
    $spanId = [guid]::NewGuid().ToString('N').Substring(0, 16)
    $correlation = "event-verification-$suffix"
    $headers = @{
        Authorization = "Bearer $($login.token)"
        traceparent = "00-$traceId-$spanId-01"
        'X-Correlation-Id' = $correlation
    }
    # Confirm discovery and the authenticated Learner path before injecting an outage.
    # A fresh account must have no profile. Never retry a profile POST after a timeout:
    # its transaction may already have committed even when Gateway returns a fallback.
    Wait-Verification {
        try {
            $null = Invoke-WebRequest -Uri "$GatewayUrl/api/v1/learners/me" -Method GET `
                -Headers $headers -UseBasicParsing -TimeoutSec 15
            return $false
        } catch {
            return $_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 404
        }
    } 'authenticated Learner route ready; fresh account has no profile'
    if ($ExerciseBrokerOutage) {
        $brokerStopped = $true
        Invoke-LocalDocker -DockerArguments @('compose', 'stop', 'kafka')
        if ($LASTEXITCODE -ne 0) { throw 'Could not stop the local verification broker.' }
        Write-Output 'INFO local Kafka stopped; creating a learner while publication is unavailable'
    }
    $profile = Invoke-VerificationApi POST '/api/v1/learners/me' $headers
    $learnerId = ([guid]$profile.id).ToString()
    $userId = ([guid]$profile.userId).ToString()
    $outbox = Get-Outbox
    if ($outbox.envelope.eventType -ne 'LearnerCreated' -or
        $outbox.envelope.eventVersion -is [string] -or $outbox.envelope.eventVersion -ne 1 -or
        $outbox.envelope.aggregateType -ne 'Learner' -or
        $outbox.envelope.aggregateId -ne $learnerId -or
        $outbox.envelope.correlationId -ne $correlation -or
        $outbox.traceparent -notlike "00-$traceId-*-01") {
        throw 'Persisted event envelope or request correlation/trace metadata is incorrect.'
    }
    Write-Output 'PASS profile creation and durable version-1 envelope with correlation/trace metadata'
    if ($ExerciseBrokerOutage) {
        Wait-Verification {
            $pending = Get-Outbox
            return $pending.status -eq 'PENDING' -and $pending.retryCount -gt 0
        } 'broker outage retains publication intent and records a retry'
        Invoke-LocalDocker -DockerArguments @('compose', 'up', '-d', '--no-deps', 'kafka')
        if ($LASTEXITCODE -ne 0) { throw 'Could not restart the verification broker.' }
        $brokerStopped = $false
    }
    Wait-Verification { (Get-Outbox).status -eq 'PUBLISHED' } 'pending event published after broker acknowledgement'
    Wait-Verification {
        $count = Invoke-VerificationSql "SELECT count(*) FROM library_schema.learner_projections WHERE user_id = '$userId' AND learner_id = '$learnerId';"
        return $count -eq '1'
    } 'Kafka event commits one Library identity projection'

    $envelope = (Get-Outbox).envelope | ConvertTo-Json -Depth 8 -Compress
    $envelope | Invoke-LocalDocker -DockerArguments @('compose', 'exec', '-T', 'kafka',
        '/opt/kafka/bin/kafka-console-producer.sh', '--bootstrap-server', 'kafka:9092',
        '--topic', 'education.learner.events')
    if ($LASTEXITCODE -ne 0) { throw 'Duplicate-delivery verification send failed.' }
    # The group-lag check waits for processing, rather than asserting immediately after send.
    Wait-Verification {
        $lines = Invoke-LocalDocker -DockerArguments @('compose', 'exec', '-T', 'kafka',
            '/opt/kafka/bin/kafka-consumer-groups.sh', '--bootstrap-server', 'kafka:9092',
            '--describe', '--group', 'library-service-group') 2>$null
        if ($LASTEXITCODE -ne 0) { return $false }
        $rows = @($lines | Where-Object { $_ -match '^library-service-group\s+education\.learner\.events\s+\d' })
        return $rows.Count -eq 3 -and @($rows | Where-Object { ($_ -split '\s+')[5] -ne '0' }).Count -eq 0
    } 'duplicate delivered; Library group has zero source lag'
    $count = Invoke-VerificationSql "SELECT count(*) FROM library_schema.learner_projections WHERE user_id = '$userId';"
    if ($count -ne '1') { throw 'Duplicate delivery changed projection cardinality.' }
    Write-Output 'PASS duplicate delivery preserves the existing identity projection'

    # Deliberately invalid fixture: no real learner data and no change to existing identity rows.
    $deadLearner = [guid]::NewGuid().ToString()
    $deadUser = [guid]::NewGuid().ToString()
    $deadEvent = [guid]::NewGuid().ToString()
    $before = Invoke-LocalDocker -DockerArguments @('compose', 'exec', '-T', 'kafka',
        '/opt/kafka/bin/kafka-get-offsets.sh', '--bootstrap-server', 'kafka:9092',
        '--topic', 'education.learner.events.dlt')
    if ($LASTEXITCODE -ne 0) { throw 'Could not inspect DLT offsets.' }
    $starts = @{}
    foreach ($line in $before) {
        if ($line -match '^education\.learner\.events\.dlt:(\d+):(\d+)$') {
            $starts[[int]$Matches[1]] = [long]$Matches[2]
        }
    }
    if ($starts.Count -ne 3) { throw 'DLT must have the same three partitions as the source.' }
    $poison = @{
        eventId = $deadEvent; eventType = 'LearnerCreated'; eventVersion = 2
        occurredAt = [DateTime]::UtcNow.ToString('o'); producer = 'learner-service'
        correlationId = 'invalid-version-verification'; aggregateType = 'Learner'; aggregateId = $deadLearner
        payload = @{ userId = $deadUser; learnerId = $deadLearner }
    } | ConvertTo-Json -Depth 8 -Compress
    $poison | Invoke-LocalDocker -DockerArguments @('compose', 'exec', '-T', 'kafka',
        '/opt/kafka/bin/kafka-console-producer.sh', '--bootstrap-server', 'kafka:9092',
        '--topic', 'education.learner.events')
    if ($LASTEXITCODE -ne 0) { throw 'Invalid-version fixture send failed.' }
    Wait-Verification {
        $ends = Invoke-LocalDocker -DockerArguments @('compose', 'exec', '-T', 'kafka',
            '/opt/kafka/bin/kafka-get-offsets.sh', '--bootstrap-server', 'kafka:9092',
            '--topic', 'education.learner.events.dlt')
        if ($LASTEXITCODE -ne 0) { return $false }
        foreach ($line in $ends) {
            if ($line -match '^education\.learner\.events\.dlt:(\d+):(\d+)$' -and
                [long]$Matches[2] -gt $starts[[int]$Matches[1]]) { return $true }
        }
        return $false
    } 'unsupported-version fixture reaches the explicitly provisioned DLT'
    $found = $false
    foreach ($partition in $starts.Keys) {
        $previousPreference = $ErrorActionPreference
        try {
            # Windows PowerShell turns redirected native stderr into error records, including
            # this expected short-tail timeout. Inspect the captured JSON instead of its exit code.
            $ErrorActionPreference = 'Continue'
            $records = Invoke-LocalDocker -DockerArguments @('compose', 'exec', '-T', 'kafka',
                '/opt/kafka/bin/kafka-console-consumer.sh', '--bootstrap-server', 'kafka:9092',
                '--topic', 'education.learner.events.dlt', '--partition', $partition,
                '--offset', $starts[$partition], '--max-messages', '20', '--timeout-ms', '15000') 2>$null
        } finally {
            $ErrorActionPreference = $previousPreference
        }
        # Console consumer times out when the selected tail has fewer than 20 records.
        foreach ($record in $records) {
            try { $decoded = $record | ConvertFrom-Json } catch { continue }
            if ($decoded.eventId -eq $deadEvent -and $decoded.eventVersion -eq 2) {
                if ($record -ne $poison) { throw 'DLT changed the original invalid-version fixture.' }
                $found = $true
            }
        }
        if ($found) { break }
    }
    if (-not $found) { throw 'Original invalid-version fixture was not found in the DLT.' }
    $count = Invoke-VerificationSql "SELECT count(*) FROM library_schema.learner_projections WHERE user_id = '$deadUser';"
    if ($count -ne '0') { throw 'Unsupported-version fixture mutated a Library projection.' }
    Write-Output 'PASS DLT retains the original rejected fixture; no projection was written'

    Wait-Verification {
        try {
            $trace = Invoke-RestMethod -Uri "http://localhost:16686/api/traces/$traceId" -TimeoutSec 5
            $services = @($trace.data[0].processes.PSObject.Properties | ForEach-Object { $_.Value.serviceName })
            return 'api-gateway' -in $services -and 'learner-service' -in $services -and 'knowledge-service' -in $services
        } catch { return $false }
    } 'Jaeger links Gateway, Learner and Kafka-fed Library in the creation trace'
    Write-Output "INFO verified Jaeger trace: $traceId"
    & (Join-Path $PSScriptRoot 'phase-01-reader-api.ps1') -GatewayUrl $GatewayUrl
} finally {
    if ($brokerStopped) {
        Invoke-LocalDocker -DockerArguments @('compose', 'up', '-d', '--no-deps', 'kafka')
        if ($LASTEXITCODE -ne 0) { Write-Error 'Cleanup failed: restart local Kafka manually.' }
    }
    if ($authenticationChanged) {
        Invoke-LocalDocker -DockerArguments @('compose', 'up', '-d', '--no-deps', 'authentication-service')
        if ($LASTEXITCODE -ne 0) { Write-Error 'Cleanup failed: restore normal Authentication Compose configuration.' }
    }
    if (Test-Path -LiteralPath $overridePath) { Remove-Item -LiteralPath $overridePath }
    Pop-Location
}
