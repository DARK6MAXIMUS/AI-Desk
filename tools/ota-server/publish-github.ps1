param(
    [Parameter(Mandatory = $true)][string]$Repo,
    [string]$Tag = "v0.1.5B",
    [string]$Apk,
    [int]$VersionCode = 105,
    [string]$VersionName = "0.1.5B"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Resolve-Path (Join-Path $root "..\..")
if (-not $Apk) { $Apk = Join-Path $repoRoot "app\build\outputs\apk\release\app-release.apk" }
if (-not (Test-Path -LiteralPath $Apk)) { throw "APK not found: $Apk. Build :app:assembleRelease first." }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw "GitHub CLI (gh) is not installed." }

$assetDir = Join-Path $root "github-release"
New-Item -ItemType Directory -Path $assetDir -Force | Out-Null
$assetApk = Join-Path $assetDir "aidesk.apk"
Copy-Item -LiteralPath $Apk -Destination $assetApk -Force

$manifest = [ordered]@{
    versionName = $VersionName
    versionCode = $VersionCode
    apkUrl = "https://github.com/$Repo/releases/download/$Tag/aidesk.apk"
    releaseNotes = "AI Desk $VersionName"
    publishedAt = (Get-Date -Format "yyyy-MM-dd")
} | ConvertTo-Json
$manifestFile = Join-Path $assetDir "update.json"
[System.IO.File]::WriteAllText($manifestFile, $manifest, [System.Text.UTF8Encoding]::new($false))

$exists = $false
try {
    gh release view $Tag --repo $Repo 1>$null 2>$null
    if ($LASTEXITCODE -eq 0) { $exists = $true }
} catch { }

if ($exists) {
    gh release upload $Tag $assetApk $manifestFile --repo $Repo --clobber
} else {
    gh release create $Tag $assetApk $manifestFile --repo $Repo --title "AI Desk $VersionName" --notes "AI Desk $VersionName"
}
if ($LASTEXITCODE -ne 0) { throw "GitHub release failed." }
Write-Host "Published https://github.com/$Repo/releases/tag/$Tag"
