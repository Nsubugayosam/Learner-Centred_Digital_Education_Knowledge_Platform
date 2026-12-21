param(
    [Parameter(Mandatory = $true)][hashtable]$RequestHeaders,
    [Parameter(Mandatory = $true)][guid]$ResourceId,
    [string]$GatewayUrl = 'http://localhost:8080',
    [string]$BackendUrl = 'http://localhost:8083',
    [string]$JaegerUrl = 'http://localhost:16686'
)

# SR-API-003, NFR-014, SR-LIB-004/005: call with an actual local learner session.
# Keep credentials, private test values, response bodies and captured logs in memory.
$ErrorActionPreference = 'Stop'
foreach ($endpoint in @($GatewayUrl, $BackendUrl, $JaegerUrl)) {
    if (([uri]$endpoint).Host -notin @('localhost', '127.0.0.1')) {
        throw 'This verification is restricted to the local Compose environment.'
    }
}
$repository = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$startedAt = [DateTime]::UtcNow.ToString('yyyy-MM-ddTHH:mm:ssZ')
$traceId = [guid]::NewGuid().ToString('N')
$headers = $RequestHeaders.Clone()
$headers.traceparent = "00-$traceId-$([guid]::NewGuid().ToString('N').Substring(0,16))-01"
$headers['X-Correlation-ID'] = 'library-privacy-' + [guid]::NewGuid().ToString('N')
$privateValue = 'PrivateReaderProbe' + [guid]::NewGuid().ToString('N')
$statePath = "/api/v1/library/resources/$ResourceId/reader-state"
$bookmarkPath = "/api/v1/library/resources/$ResourceId/bookmarks"

function Invoke-PrivacyApi {
    param([string]$BaseUrl, [string]$Path, [string]$Method, $RawBody = $null,
          [hashtable]$AuthHeaders = $headers)
    $request = @{
        Uri = "$BaseUrl$Path"; Method = $Method; Headers = $AuthHeaders
        ContentType = 'application/json'; UseBasicParsing = $true; TimeoutSec = 20
    }
    if ($null -ne $RawBody) { $request.Body = $RawBody }
    try {
        $response = Invoke-WebRequest @request
        $status = [int]$response.StatusCode
        $content = $response.Content
        $responseHeaders = $response.Headers
    } catch {
        if (-not $_.Exception.Response) { throw "Privacy probe connection failed: $Method $Path" }
        $status = [int]$_.Exception.Response.StatusCode
        $responseHeaders = $_.Exception.Response.Headers
        if ($_.ErrorDetails.Message) { $content = $_.ErrorDetails.Message } else {
            $reader = New-Object IO.StreamReader($_.Exception.Response.GetResponseStream())
            try { $content = $reader.ReadToEnd() } finally { $reader.Dispose() }
        }
    }
    $json = if ($content) { try { $content | ConvertFrom-Json } catch { $null } } else { $null }
    return [pscustomobject]@{Status=$status; Content=$content; Json=$json; Headers=$responseHeaders}
}

function Assert-PrivacyStatus {
    param($Response, [int]$Expected)
    if ($Response.Status -ne $Expected) { throw "Privacy probe expected HTTP $Expected, got $($Response.Status)" }
    if ([string]$Response.Headers['Cache-Control'] -notmatch 'no-store' -or
        [string]$Response.Headers['X-Frame-Options'] -ne 'DENY') {
        throw 'Privacy probe lost security response headers.'
    }
}

$before = Invoke-PrivacyApi $GatewayUrl $statePath GET
Assert-PrivacyStatus $before 200
$beforeBookmarks = Invoke-PrivacyApi $GatewayUrl '/api/v1/library/bookmarks' GET
Assert-PrivacyStatus $beforeBookmarks 200
$bodies = @(
    @{Path=$statePath; Method='PUT'; Body=('{"position":' + $privateValue + '}')},
    @{Path=$statePath; Method='PUT'; Body=('{"position":"' + $privateValue + '","percentageComplete":"' + $privateValue + '"}')},
    @{Path=$statePath; Method='PUT'; Body=$null},
    @{Path=$bookmarkPath; Method='POST'; Body=('{"note":' + $privateValue + '}')}
)
foreach ($base in @($GatewayUrl, $BackendUrl)) {
    foreach ($case in $bodies) {
        $result = Invoke-PrivacyApi $base $case.Path $case.Method $case.Body
        Assert-PrivacyStatus $result 400
        if ($result.Json.errorCode -ne 'INVALID_REQUEST_BODY' -or
            $result.Json.message -ne 'A valid JSON request body is required.' -or
            $result.Json.path -ne $case.Path -or -not $result.Json.timestamp -or
            $result.Content.Contains($privateValue)) { throw 'Unsafe or incomplete Library error envelope.' }
    }
    foreach ($case in @($bodies[0], $bodies[3])) {
        Assert-PrivacyStatus (Invoke-PrivacyApi $base $case.Path $case.Method $case.Body @{}) 401
    }
}
$after = Invoke-PrivacyApi $GatewayUrl $statePath GET
Assert-PrivacyStatus $after 200
$afterBookmarks = Invoke-PrivacyApi $GatewayUrl '/api/v1/library/bookmarks' GET
Assert-PrivacyStatus $afterBookmarks 200
if ($before.Content -ne $after.Content -or $beforeBookmarks.Content -ne $afterBookmarks.Content) {
    throw 'Rejected input changed reader state or bookmarks.'
}
Write-Output 'PASS Gateway/backend safe 400 envelopes and headers; anonymous 401; rejected input leaves state unchanged'

try {
    $validBody = @{position=$privateValue; percentageComplete=50.25} | ConvertTo-Json -Compress
    $saved = Invoke-PrivacyApi $GatewayUrl $statePath PUT $validBody
    Assert-PrivacyStatus $saved 200
    $resumed = Invoke-PrivacyApi $GatewayUrl $statePath GET
    Assert-PrivacyStatus $resumed 200
    if ($resumed.Json.position -ne $privateValue -or $resumed.Json.percentageComplete -ne 50.25) {
        throw 'Valid private reader state failed to round-trip.'
    }
} finally {
    $restore = @{position=$before.Json.position; percentageComplete=$before.Json.percentageComplete} |
        ConvertTo-Json -Compress
    Assert-PrivacyStatus (Invoke-PrivacyApi $GatewayUrl $statePath PUT $restore) 200
}
Write-Output 'PASS valid private state round-trip; original verification state restored'

$deadline = [DateTime]::UtcNow.AddSeconds(45)
$trace = $null
do {
    try {
        $candidate = Invoke-RestMethod "$JaegerUrl/api/traces/$traceId" -TimeoutSec 5
        $services = @($candidate.data[0].processes.PSObject.Properties | ForEach-Object {$_.Value.serviceName})
        $serverSpans = @($candidate.data[0].spans | Where-Object {
            @($_.tags | Where-Object {$_.key -eq 'span.kind' -and $_.value -eq 'server'}).Count
        })
        # Eleven Gateway calls (two server spans each) plus four direct backend calls.
        if ('api-gateway' -in $services -and 'knowledge-service' -in $services -and $serverSpans.Count -ge 26) {
            $trace = $candidate
        }
    } catch { }
    if (-not $trace) { Start-Sleep -Seconds 1 }
} while (-not $trace -and [DateTime]::UtcNow -lt $deadline)
if (-not $trace) { throw 'Expected Gateway/Library request spans were not exported to Jaeger.' }
if (($trace | ConvertTo-Json -Depth 60 -Compress).Contains($privateValue)) {
    throw 'Trace contains private reader input.'
}
$previousPreference = $ErrorActionPreference
try {
    $ErrorActionPreference = 'Continue'
    $logs = docker compose --project-directory $repository logs --no-color --since $startedAt knowledge-service api-gateway 2>&1
    $dockerExit = $LASTEXITCODE
} finally { $ErrorActionPreference = $previousPreference }
if ($dockerExit -ne 0) { throw 'Could not inspect Library/Gateway logs.' }
if (($logs | ForEach-Object {$_.ToString()} | Out-String).Contains($privateValue)) {
    throw 'Library/Gateway logs contain private reader input.'
}
Write-Output "PASS private input absent from Gateway/Library logs and Jaeger trace $traceId"
