# Installs an older published Jolpai, then the new installer over it while Jolpai runs, and checks
# that the new files are in use without a restart. Needs an administrator PowerShell; for CI or a
# test computer without Jolpai.
#   test-update.ps1 <old installer> <new installer> <new JolpaiEngine.dll>
param([Parameter(Mandatory)][string]$Old, [Parameter(Mandatory)][string]$New, [Parameter(Mandatory)][string]$Engine)
$ErrorActionPreference = "Stop"
$app = "$env:ProgramFiles\Jolpai"
$failed = $false

function Check([string]$what, [bool]$ok) {
    Write-Host "$(if ($ok) { 'ok  ' } else { 'FAIL' })  $what"
    if (-not $ok) { $script:failed = $true }
}
function Install([string]$setup) {
    $p = Start-Process $setup -ArgumentList "/VERYSILENT", "/SUPPRESSMSGBOXES", "/NORESTART" -PassThru
    $null = $p.Handle
    if (-not $p.WaitForExit(120000)) { Stop-Process -Id $p.Id; return -1 }
    Start-Sleep 6 # Jolpai starts and loads
    return $p.ExitCode
}
function Running { @(Get-Process Jolpai -ErrorAction SilentlyContinue | Where-Object { $_.Path -eq "$app\Jolpai.exe" }) }
function Version([string]$file) { (Get-Item $file).VersionInfo.ProductVersion }

if (Test-Path $app) { throw "Jolpai is already installed here" }
Check "the old version installs" ((Install $Old) -eq 0)
$before = Version "$app\Jolpai.exe"
$oldProcess = Running
Check "Jolpai $before is running" ($oldProcess.Count -eq 1)

Check "the new version installs over it" ((Install $New) -eq 0)
$after = Version "$app\Jolpai.exe"
$expected = [regex]::Match((Split-Path $New -Leaf), '^Jolpai-(.+)-Setup\.exe$').Groups[1].Value
Check "Jolpai.exe is now $expected (it was $before, it is $after)" ($after -eq $expected -and $after -ne $before)
Get-Item "$app\Jolpai.exe" | ForEach-Object { $_.VersionInfo | Format-List ProductName, ProductVersion, ProductVersionRaw, FileVersionRaw | Out-String | Write-Host }
Check "the engine is the new one" ((Get-FileHash "$app\JolpaiEngine.dll").Hash -eq (Get-FileHash $Engine).Hash)
$now = Running
Check "one Jolpai is running, started by the update" ($now.Count -eq 1 -and $now[0].Id -notin $oldProcess.Id)

if ($failed) { throw "The update check failed" }
Write-Host "All good"
