param(
    [string]$Apk,
    [int]$VersionCode = 105,
    [string]$VersionName = "0.1.5B",
    [string]$BaseUrl = "http://127.0.0.1:8080",
    [string]$ReleaseNotes = "Stability, smoothness and OTA update fixes."
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$repo = Resolve-Path (Join-Path $root "..\..")
if (-not $Apk) { $Apk = Join-Path $repo "app\build\outputs\apk\debug\app-debug.apk" }
if (-not (Test-Path -LiteralPath $Apk)) { throw "APK not found: $Apk" }

Copy-Item -LiteralPath $Apk -Destination (Join-Path $root "aidesk.apk") -Force
$manifest = [ordered]@{
    versionName = $VersionName
    versionCode = $VersionCode
    apkUrl = "$BaseUrl/aidesk.apk"
    releaseNotes = $ReleaseNotes
    publishedAt = (Get-Date -Format "yyyy-MM-dd")
} | ConvertTo-Json
[System.IO.File]::WriteAllText(
    (Join-Path $root "update.json"),
    $manifest,
    [System.Text.UTF8Encoding]::new($false)
)
Write-Host "Published: $VersionName ($VersionCode)"
Write-Host "Manifest: $BaseUrl/update.json"
