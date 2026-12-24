param(
    [int]$Port = 8080
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$listener = [System.Net.HttpListener]::new()
$listener.Prefixes.Add("http://127.0.0.1:$Port/")
$listener.Start()
Write-Host "OTA server: http://127.0.0.1:$Port/update.json"
Write-Host "USB device port forward: adb reverse tcp:$Port tcp:$Port"
try {
    while ($listener.IsListening) {
        $context = $listener.GetContext()
        $rel = $context.Request.Url.AbsolutePath.TrimStart('/')
        if ([string]::IsNullOrEmpty($rel)) { $rel = "update.json" }
        $path = Join-Path $root $rel
        if (Test-Path -LiteralPath $path -PathType Leaf) {
            $bytes = [System.IO.File]::ReadAllBytes($path)
            if ($path.EndsWith(".json")) {
                $context.Response.ContentType = "application/json; charset=utf-8"
            } elseif ($path.EndsWith(".apk")) {
                $context.Response.ContentType = "application/vnd.android.package-archive"
            } else {
                $context.Response.ContentType = "application/octet-stream"
            }
            $context.Response.ContentLength64 = $bytes.Length
            $context.Response.OutputStream.Write($bytes, 0, $bytes.Length)
        } else {
            $context.Response.StatusCode = 404
        }
        $context.Response.Close()
    }
} finally {
    $listener.Stop()
}
