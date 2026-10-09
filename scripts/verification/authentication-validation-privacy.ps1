param(
    [string]$GatewayUrl = 'http://localhost:8080',
    [string]$BackendUrl = 'http://localhost:8081',
    [string]$JaegerUrl = 'http://localhost:16686'
)

$ErrorActionPreference = 'Stop'
foreach ($endpoint in @($GatewayUrl, $BackendUrl, $JaegerUrl)) {
    if (([uri]$endpoint).Host -notin @('localhost', '127.0.0.1')) {
        throw 'This verification script is restricted to the local Compose environment.'
    }
}

# Creates one local test user and requests an OTP challenge. It never changes 2FA settings,
# obtains an OTP/token, or prints credentials, request bodies, service logs or trace contents.
$repository = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$startedAt = [DateTime]::UtcNow.ToString('yyyy-MM-ddTHH:mm:ssZ')
$traceId = [guid]::NewGuid().ToString('N')
$headers = @{ traceparent = "00-$traceId-$([guid]::NewGuid().ToString('N').Substring(0, 16))-01" }

# Backend health can precede Eureka/Gateway cache refresh after a service recreation.
# Gateway allows this route, while Authentication protects it with 401. Keep that boundary.
$readyDeadline = [DateTime]::UtcNow.AddSeconds(60)
$routeReady = $false
do {
    try {
        $null = Invoke-WebRequest -Uri "$GatewayUrl/api/v1/auth/v3/api-docs" `
            -UseBasicParsing -TimeoutSec 5
    } catch {
        $routeReady = $_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 401
    }
    if (-not $routeReady) { Start-Sleep -Seconds 1 }
} while (-not $routeReady -and [DateTime]::UtcNow -lt $readyDeadline)
if (-not $routeReady) { throw 'Gateway discovery route did not become ready.' }
Write-Output 'PASS Gateway discovery route ready; Authentication documentation remains protected'

function Invoke-Probe {
    param([string]$BaseUrl, [string]$Path, [string]$Method = 'POST', $RawBody = $null,
          [hashtable]$RequestHeaders = @{})
    $request = @{
        Uri = "$BaseUrl$Path"; Method = $Method; Headers = $RequestHeaders
        ContentType = 'application/json'; UseBasicParsing = $true; TimeoutSec = 15
    }
    if ($null -ne $RawBody) { $request.Body = $RawBody }
    try {
        $response = Invoke-WebRequest @request
        $status = [int]$response.StatusCode
        $responseHeaders = $response.Headers
        $content = $response.Content
    } catch {
        if ($null -eq $_.Exception.Response) { throw "Probe connection failed: $Method $Path" }
        $status = [int]$_.Exception.Response.StatusCode
        $responseHeaders = $_.Exception.Response.Headers
        if ($_.ErrorDetails.Message) {
            $content = $_.ErrorDetails.Message
        } else {
            $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
            try { $content = $reader.ReadToEnd() } finally { $reader.Dispose() }
        }
    }
    $json = if ($content) { try { $content | ConvertFrom-Json } catch { $null } } else { $null }
    return [pscustomobject]@{ Status = $status; Content = $content; Json = $json; Headers = $responseHeaders }
}

function Assert-Response {
    param($Response, [int]$Expected, [string]$Step, [string]$ErrorCode = $null)
    if ($Response.Status -ne $Expected) {
        throw "$Step expected HTTP $Expected, received $($Response.Status)"
    }
    if ($ErrorCode -and $Response.Json.errorCode -ne $ErrorCode) {
        throw "$Step did not return the expected safe error code."
    }
    $cache = [string]$Response.Headers['Cache-Control']
    $frame = [string]$Response.Headers['X-Frame-Options']
    if ($cache -notmatch 'no-store' -or $cache -notmatch 'no-cache' -or $frame -ne 'DENY') {
        throw "$Step did not preserve cache protection and frame-denial response headers."
    }
    Write-Output "PASS $Step -> HTTP $Expected"
}

$signupPath = '/api/v1/auth/public/signup'
Assert-Response (Invoke-Probe $GatewayUrl $signupPath -RawBody '{}') 400 'missing fields' 'VALIDATION_FAILED'
Assert-Response (Invoke-Probe $GatewayUrl $signupPath) 400 'missing body' 'INVALID_REQUEST_BODY'

$rejectedPassword = 'Q' + [guid]::NewGuid().ToString('N').Substring(0, 4) + '7!'
$invalidEmail = 'invalid-email-' + [guid]::NewGuid().ToString('N')
$invalid = @{
    firstName = 'Validation'; lastName = 'Probe'; email = $invalidEmail
    mobileNumber = '+256700000001'; password = $rejectedPassword; confirmPassword = $rejectedPassword
} | ConvertTo-Json -Compress
$rejected = Invoke-Probe $GatewayUrl $signupPath -RawBody $invalid -RequestHeaders $headers
Assert-Response $rejected 400 'rejected email/password' 'VALIDATION_FAILED'
if ('password' -notin @($rejected.Json.details.fieldErrors.field) -or
    'email' -notin @($rejected.Json.details.fieldErrors.field)) {
    throw 'Validation response did not identify the invalid fields.'
}

$parsingInput = 'PrivateParsingInput' + [guid]::NewGuid().ToString('N')
$malformed = Invoke-Probe $GatewayUrl $signupPath -RawBody ('{"password":' + $parsingInput + '}')
Assert-Response $malformed 400 'malformed JSON' 'INVALID_REQUEST_BODY'
foreach ($privateValue in @($rejectedPassword, $invalidEmail, $parsingInput)) {
    if ($rejected.Content.Contains($privateValue) -or $malformed.Content.Contains($privateValue)) {
        throw 'A validation response echoed private test input.'
    }
}
Write-Output 'PASS error responses contain field/code metadata without private values'

$email = 'validation-' + [guid]::NewGuid().ToString('N') + '@example.test'
$password = 'Validation9!' + [guid]::NewGuid().ToString('N')
$valid = @{
    firstName = 'Validation'; lastName = 'Regression'; email = $email
    mobileNumber = '+256700000001'; password = $password; confirmPassword = $password
} | ConvertTo-Json -Compress
$created = Invoke-Probe $GatewayUrl $signupPath -RawBody $valid
Assert-Response $created 201 'valid public signup'
if (-not $created.Json.id -or $created.Json.status -ne 'ACTIVE') { throw 'Signup result is incomplete.' }
$login = Invoke-Probe $GatewayUrl '/api/v1/auth/login' -RawBody (
    @{ email = $email; password = $password } | ConvertTo-Json -Compress)
Assert-Response $login 200 'normal login challenge'
if (-not $login.Json.sessionId -or $login.Json.token -or $login.Json.refreshToken) {
    throw 'Normal 2FA challenge was not preserved.'
}
Write-Output 'PASS login requires OTP and issues no access/refresh token'
Assert-Response (Invoke-Probe $GatewayUrl '/api/v1/auth/users' -Method GET) 401 'Gateway anonymous administration'
Assert-Response (Invoke-Probe $BackendUrl '/api/v1/auth/users' -Method GET) 401 'backend anonymous administration'
Assert-Response (Invoke-Probe $GatewayUrl '/api/v1/auth/v3/api-docs' -Method GET) 401 'protected Authentication documentation'
Write-Output 'PASS success, validation and access-denied responses retain cache/frame protection headers'

$deadline = [DateTime]::UtcNow.AddSeconds(45)
$trace = $null
do {
    try {
        $candidate = Invoke-RestMethod -Uri "$JaegerUrl/api/traces/$traceId" -TimeoutSec 5
        $services = @($candidate.data[0].processes.PSObject.Properties | ForEach-Object { $_.Value.serviceName })
        if ('api-gateway' -in $services -and 'authentication-service' -in $services) { $trace = $candidate }
    } catch { }
    if ($null -eq $trace) { Start-Sleep -Seconds 1 }
} while ($null -eq $trace -and [DateTime]::UtcNow -lt $deadline)
if ($null -eq $trace) { throw 'Validation request was not observable across Gateway and Authentication.' }
$traceContent = $trace | ConvertTo-Json -Depth 50 -Compress
foreach ($privateValue in @($rejectedPassword, $invalidEmail, $parsingInput, $password)) {
    if ($traceContent.Contains($privateValue)) { throw 'Trace contains private test input.' }
}
Write-Output "PASS Gateway/Authentication validation trace has no private test values: $traceId"

$previousPreference = $ErrorActionPreference
try {
    # Docker may use stderr for progress. Capture all text privately and check native exit status.
    $ErrorActionPreference = 'Continue'
    $serviceLogs = & docker compose --project-directory $repository logs --no-color --since $startedAt `
        authentication-service api-gateway 2>&1
    $dockerExit = $LASTEXITCODE
} finally { $ErrorActionPreference = $previousPreference }
if ($dockerExit -ne 0) { throw 'Could not inspect service logs for privacy verification.' }
$logContent = ($serviceLogs | ForEach-Object { $_.ToString() }) -join "`n"
foreach ($privateValue in @($rejectedPassword, $invalidEmail, $parsingInput, $password)) {
    if ($logContent.Contains($privateValue)) { throw 'Service logs contain private test input.' }
}
Write-Output 'PASS Gateway and Authentication logs contain no rejected input or test password'
