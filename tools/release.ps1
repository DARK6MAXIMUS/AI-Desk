param(
    [string]$Message = "",
    [switch]$NoDownload
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location -LiteralPath $root

$gh = $null
if (Get-Command gh -ErrorAction SilentlyContinue) {
    $gh = "gh"
} elseif (Test-Path -LiteralPath "C:\Program Files\GitHub CLI\gh.exe") {
    $gh = "C:\Program Files\GitHub CLI\gh.exe"
} else {
    throw "GitHub CLI (gh) не установлен. Установите: winget install GitHub.cli"
}

$gradleText = Get-Content -LiteralPath (Join-Path $root "app\build.gradle.kts") -Raw -Encoding UTF8
$versionName = [regex]::Match($gradleText, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
$versionCode = [regex]::Match($gradleText, 'versionCode\s*=\s*(\d+)').Groups[1].Value
if (-not $versionName -or -not $versionCode) {
    throw "Не удалось прочитать versionName/versionCode из app\build.gradle.kts"
}
$tag = "v$versionName"

$repo = (& $gh repo view --json nameWithOwner -q .nameWithOwner 2>$null | Out-String).Trim()
if (-not $repo) {
    throw "Не удалось определить GitHub-репозиторий. Проверьте: gh auth status"
}

$remoteTag = git ls-remote --tags origin "refs/tags/$tag"
if ($remoteTag) {
    throw "Тег $tag уже есть на GitHub. Поднимите versionCode и versionName в app\build.gradle.kts."
}

Write-Host "Версия: $versionName ($versionCode), тег: $tag, репозиторий: $repo"

$status = git status --porcelain
if ($status) {
    $secretFiles = @()
    foreach ($line in $status) {
        if ($line.Length -lt 4) { continue }
        $path = $line.Substring(3).Trim().Trim('"')
        if ($path -match '(?i)(\.keystore$|\.jks$|\.p12$|\.pfx$|keystore\.properties$|local\.properties$|(^|/)\.env$)') {
            $secretFiles += $path
        }
    }
    if ($secretFiles.Count -gt 0) {
        throw "В рабочем дереве файлы с секретами, коммит остановлен: $($secretFiles -join ', ')"
    }
    git add -A
    $commitMessage = if ($Message) { $Message } else { "Release $versionName" }
    git commit -m $commitMessage
    if ($LASTEXITCODE -ne 0) { throw "Не удалось создать коммит" }
} else {
    Write-Host "Незакоммиченных изменений нет"
}

git push origin main
if ($LASTEXITCODE -ne 0) { throw "Не удалось выполнить push main" }

git tag $tag
if ($LASTEXITCODE -ne 0) { throw "Не удалось создать тег $tag" }
git push origin $tag
if ($LASTEXITCODE -ne 0) { throw "Не удалось отправить тег $tag" }

$runId = $null
for ($i = 0; $i -lt 20 -and -not $runId; $i++) {
    $raw = & $gh run list --repo $repo --workflow "Release APK" --limit 10 --json databaseId,headBranch 2>$null
    if ($raw) {
        $runs = $raw | ConvertFrom-Json
        $run = $runs | Where-Object { $_.headBranch -eq $tag } | Sort-Object databaseId -Descending | Select-Object -First 1
        if ($run) { $runId = $run.databaseId }
    }
    if (-not $runId) { Start-Sleep -Seconds 3 }
}
if (-not $runId) { throw "Не найден запуск workflow Release APK для тега $tag" }

Write-Host "Workflow запущен (ID $runId), ждём сборку..."
& $gh run watch $runId --repo $repo --exit-status
if ($LASTEXITCODE -ne 0) { throw "Сборка релиза завершилась ошибкой. Смотрите: gh run view $runId --log-failed" }

if (-not $NoDownload) {
    $dist = Join-Path $root "dist"
    New-Item -ItemType Directory -Path $dist -Force | Out-Null
    & $gh release download $tag --repo $repo --pattern "aidesk.apk" --dir $dist --clobber
    if ($LASTEXITCODE -ne 0) { throw "Не удалось скачать APK релиза" }
    $target = Join-Path $dist "aidesk-$versionName.apk"
    Move-Item -LiteralPath (Join-Path $dist "aidesk.apk") -Destination $target -Force
    Write-Host "APK готов: $target"
}

Write-Host "Релиз опубликован: https://github.com/$repo/releases/tag/$tag"
Write-Host "OTA-манифест: https://github.com/$repo/releases/latest/download/update.json"
