param([string]$Name = 'dashboard')

# Headless Chrome screenshot of one workbench view -> docs/ui/<name>.png
# PowerShell 5 reads .ps1 as GBK: this file is ASCII-only on purpose.
Add-Type -AssemblyName System.IO.Compression.FileSystem
$ErrorActionPreference = 'Stop'
$chrome = 'C:\Program Files\Google\Chrome\Application\chrome.exe'
$root = 'D:\package\' + [char]0x4F5C + [char]0x54C1 + [char]0x96C6 + '\ISoftTestManagement\source\zekun-test-platform'
$outDir = Join-Path $root 'docs\ui'
if (-not (Test-Path -LiteralPath $outDir)) { New-Item -ItemType Directory -Path $outDir | Out-Null }

# The report page is empty until a snapshot exists: create one first.
try {
    [void](Invoke-WebRequest -Uri 'http://localhost:8080/api/reports/plans/plan-v23' -Method POST -UseBasicParsing -TimeoutSec 15)
} catch {
    Write-Verbose 'report already exists or plan missing'
}

$shot = Join-Path $outDir "$Name.png"
$fresh = $true
if (Test-Path -LiteralPath $shot) { Remove-Item -LiteralPath $shot -Force }

# A single long-lived browser instance reuses the screenshot profile; Chrome then
# returns the previous page instead of the requested URL. Use a dedicated profile
# per invocation and retry once in a clean profile.
for ($i = 1; $i -le 2; $i++) {
    $udd = Join-Path $env:TEMP ("zk-shot-" + $Name + "-" + [guid]::NewGuid().ToString('N').Substring(0, 8))
    $p = Start-Process -FilePath $chrome -ArgumentList @(
        '--headless=new', '--disable-gpu', '--hide-scrollbars', '--no-first-run',
        '--no-default-browser-check', '--window-size=1440,900', '--virtual-time-budget=7000',
        "--user-data-dir=$udd", "--screenshot=$shot", "http://localhost:8080/?view=$Name"
    ) -PassThru -Wait
    if (Test-Path -LiteralPath $shot) { break }
    Start-Sleep -Seconds 1
}

if (Test-Path -LiteralPath $shot) { Write-Output ("{0} -> {1} bytes" -f $Name, (Get-Item -LiteralPath $shot).Length) } else { Write-Output "FAILED: $Name" }
