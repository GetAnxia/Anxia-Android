param(
    [string]$OasSource = "E:\yys\OnmyojiAutoScript-v0.1.0",
    [string]$RuntimeVersion = (Get-Date -Format "yyyy.MM.dd.HHmm"),
    [string]$RuntimeNotes = "Anxia 安卓任务与识别资源更新"
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$outDir = Join-Path $root 'dist\update'
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
python (Join-Path $OasSource 'dev_tools\export_android_runtime.py') --source $OasSource --output $outDir --version $RuntimeVersion
if ($LASTEXITCODE -ne 0) { throw '导出 oas-runtime.zip 失败' }

$zipSrc = Join-Path $outDir 'oas-runtime.zip'

$sha = (Get-FileHash -LiteralPath $zipSrc -Algorithm SHA256).Hash.ToLowerInvariant()
$payload = [ordered]@{
    runtimeVersion     = $RuntimeVersion
    runtimeSha256      = $sha
    runtimeNotes       = $RuntimeNotes
}
$jsonText = $payload | ConvertTo-Json -Depth 4
[System.IO.File]::WriteAllText((Join-Path $outDir 'update.json'), $jsonText + "`n", (New-Object System.Text.UTF8Encoding $false))

Write-Host "Update bundle ready in: $outDir"
Write-Host "  - update.json"
Write-Host "  - oas-runtime.zip (sha256=$sha)"
Write-Host "  - manifest.json"
Write-Host "Private release target: GetAnxia/OAS, tag android-runtime"
