param([string]$GatewayUrl = 'http://localhost:8080')

$ErrorActionPreference = 'Stop'

# SR-LRN-001/002, SR-LIB-004/005/008: real HTTP and Kafka-fed reader-state
# verification. Requires the local Compose stack, demo resource metadata, and
# password-only local login. Does not change authentication settings or inspect
# another service's database. Creates two disposable local users and their data.
# Tokens and generated passwords stay in memory and are never written to output.
function Invoke-Api {
    param([string]$Method, [string]$Path, [hashtable]$Headers = @{}, $Body = $null)
    $request = @{
        Uri = "$GatewayUrl$Path"
        Method = $Method
        Headers = $Headers
        UseBasicParsing = $true
        TimeoutSec = 15
    }
    if ($null -ne $Body) {
        $request.ContentType = 'application/json'
        $request.Body = $Body | ConvertTo-Json -Depth 6 -Compress
    }
    try {
        $response = Invoke-WebRequest @request
        $content = if ($response.Content) { $response.Content | ConvertFrom-Json } else { $null }
        return [pscustomobject]@{ Status = [int]$response.StatusCode; Json = $content }
    } catch {
        if ($null -eq $_.Exception.Response) { throw "HTTP connection failed: $Method $Path" }
        return [pscustomobject]@{ Status = [int]$_.Exception.Response.StatusCode; Json = $null }
    }
}

function Assert-Status {
    param($Response, [int]$Expected, [string]$Step)
    if ($Response.Status -ne $Expected) {
        throw "$Step expected HTTP $Expected, received $($Response.Status)"
    }
    Write-Output "PASS $Step -> HTTP $Expected"
}

function New-TestLearner {
    $suffix = [guid]::NewGuid().ToString('N')
    $email = "handover-$suffix@example.test"
    $password = 'Handover9!' + [guid]::NewGuid().ToString('N')
    $signup = Invoke-Api POST '/api/v1/auth/public/signup' @{} @{
        firstName = 'Reader'; lastName = 'Verification'; email = $email
        mobileNumber = '+256700000001'; password = $password; confirmPassword = $password
    }
    if ($signup.Status -ne 201) { throw "Signup expected HTTP 201, received $($signup.Status)" }
    $login = Invoke-Api POST '/api/v1/auth/login' @{} @{ email = $email; password = $password }
    if ($login.Status -ne 200 -or -not $login.Json.token) {
        throw 'Password-only test login unavailable; use an explicitly isolated local verification environment.'
    }
    $headers = @{ Authorization = "Bearer $($login.Json.token)" }
    $learner = Invoke-Api POST '/api/v1/learners/me' $headers
    if ($learner.Status -ne 201 -or -not $learner.Json.createdAt) {
        throw "Learner creation failed or timestamp missing (HTTP $($learner.Status))"
    }
    if ($learner.Json.userId -ne $login.Json.userId -or $learner.Json.id -eq $login.Json.userId) {
        throw 'Learner profile does not preserve a separate identity linked to the authenticated user.'
    }
    Write-Output 'PASS signup, login, independent learner profile; creation timestamp present'
    return $headers
}

Assert-Status (Invoke-Api GET '/api/v1/library/resources') 400 'missing concept parameter rejected as client error'
Assert-Status (Invoke-Api GET '/api/v1/library/resources?conceptId=not-a-uuid') 400 'invalid concept parameter rejected as client error'
$subjects = Invoke-Api GET '/api/v1/curriculum/subjects'
Assert-Status $subjects 200 'public subject browse'
$subject = @($subjects.Json)[0]
if (-not $subject.id) { throw 'Verification requires demo curriculum data.' }
$concepts = Invoke-Api GET "/api/v1/curriculum/subjects/$($subject.id)/concepts"
Assert-Status $concepts 200 'public concept browse'
$concept = @($concepts.Json)[0]
if (-not $concept.id) { throw 'Verification requires a demo concept.' }
$resources = Invoke-Api GET "/api/v1/library/resources?conceptId=$($concept.id)"
Assert-Status $resources 200 'public resource discovery by concept'
$resource = @($resources.Json)[0]
if (-not $resource.id) { throw 'Verification requires at least one demo resource.' }
$statePath = "/api/v1/library/resources/$($resource.id)/reader-state"
$bookmarkPath = "/api/v1/library/resources/$($resource.id)/bookmarks"

Assert-Status (Invoke-Api GET $statePath) 401 'anonymous reader-state denied'
Assert-Status (Invoke-Api GET '/api/v1/library/bookmarks') 401 'anonymous bookmarks denied'
Assert-Status (Invoke-Api PUT $statePath @{} @{ position = 'page:1' }) 401 'anonymous state write denied'
Assert-Status (Invoke-Api POST $bookmarkPath @{} @{ position = 'page:1' }) 401 'anonymous bookmark write denied'
Assert-Status (Invoke-Api DELETE "/api/v1/library/bookmarks/$([guid]::NewGuid())") 401 'anonymous bookmark removal denied'

# Suppress function progress from the return pipeline while retaining readable output.
$firstResult = @(New-TestLearner)
$firstResult | Where-Object { $_ -is [string] } | Write-Output
$firstHeaders = $firstResult[-1]
$secondResult = @(New-TestLearner)
$secondResult | Where-Object { $_ -is [string] } | Write-Output
$secondHeaders = $secondResult[-1]

foreach ($headers in @($firstHeaders, $secondHeaders)) {
    $deadline = [DateTime]::UtcNow.AddSeconds(60)
    do {
        $projected = Invoke-Api GET '/api/v1/library/bookmarks' $headers
        if ($projected.Status -eq 200) { break }
        if ($projected.Status -ne 409) { throw "Projection check returned HTTP $($projected.Status)" }
        Start-Sleep -Seconds 2
    } while ([DateTime]::UtcNow -lt $deadline)
    Assert-Status $projected 200 'Kafka-fed learner projection available'
}

$saved = Invoke-Api PUT $statePath $firstHeaders @{ position = 'page:7'; percentageComplete = 35 }
Assert-Status $saved 200 'save reading state'
$resumed = Invoke-Api GET $statePath $firstHeaders
Assert-Status $resumed 200 'resume saved state'
if ($resumed.Json.position -ne 'page:7' -or $resumed.Json.percentageComplete -ne 35) {
    throw 'Reading position or percentage did not round-trip.'
}
$bookmark = Invoke-Api POST $bookmarkPath $firstHeaders @{ position = 'page:7'; note = 'Verification bookmark' }
Assert-Status $bookmark 200 'create bookmark'
& (Join-Path $PSScriptRoot 'library-request-privacy.ps1') -RequestHeaders $firstHeaders `
    -ResourceId $resource.id -GatewayUrl $GatewayUrl
$bookmarks = Invoke-Api GET '/api/v1/library/bookmarks' $firstHeaders
Assert-Status $bookmarks 200 'list own bookmarks'
if (@($bookmarks.Json | Where-Object { $_.id -eq $bookmark.Json.id }).Count -ne 1) {
    throw 'Created bookmark missing from own list.'
}
Assert-Status (Invoke-Api GET $statePath $secondHeaders) 404 'second learner cannot read first learner state'
$otherBookmarks = Invoke-Api GET '/api/v1/library/bookmarks' $secondHeaders
Assert-Status $otherBookmarks 200 'second learner bookmark list'
if (@($otherBookmarks.Json).Count -ne 0) { throw 'Fresh second learner has unexpected bookmarks.' }
Assert-Status (Invoke-Api DELETE "/api/v1/library/bookmarks/$($bookmark.Json.id)" $secondHeaders) 404 'second learner cannot remove first learner bookmark'
$retained = Invoke-Api GET '/api/v1/library/bookmarks' $firstHeaders
Assert-Status $retained 200 'list bookmarks after unauthorized removal'
if (@($retained.Json | Where-Object { $_.id -eq $bookmark.Json.id }).Count -ne 1) {
    throw 'Unauthorized removal changed the owner bookmark.'
}
Assert-Status (Invoke-Api DELETE "/api/v1/library/bookmarks/$($bookmark.Json.id)" $firstHeaders) 204 'owner removes bookmark'
$afterRemoval = Invoke-Api GET '/api/v1/library/bookmarks' $firstHeaders
Assert-Status $afterRemoval 200 'list bookmarks after owner removal'
if (@($afterRemoval.Json).Count -ne 0) { throw 'Removed bookmark remains in the owner list.' }
Write-Output 'PASS reader-state/bookmark API journey and two-learner isolation; no content-reader or browser verification claimed'
