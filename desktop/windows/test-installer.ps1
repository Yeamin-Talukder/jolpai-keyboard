# Installs the built Jolpai silently, types with the installed copy, and uninstalls it again. Needs an
# administrator PowerShell; meant for CI or a test computer without Jolpai.
$ErrorActionPreference = "Stop"
$out = "$PSScriptRoot\build\test"
New-Item -ItemType Directory -Force $out | Out-Null
$app = "$env:ProgramFiles\Jolpai"
$class = "CLSID\{AFAB1D86-000B-430F-87AC-5C77998FC0AE}\InprocServer32"
$failed = $false

function Check([string]$what, [bool]$ok) {
    Write-Host "$(if ($ok) { 'ok  ' } else { 'FAIL' })  $what"
    if (-not $ok) { $script:failed = $true }
}
function RunFor([string]$program, [string[]]$arguments, [int]$seconds) {
    $p = Start-Process $program -ArgumentList $arguments -PassThru
    $null = $p.Handle
    if (-not $p.WaitForExit($seconds * 1000)) { Stop-Process -Id $p.Id; return -1 }
    return $p.ExitCode
}
# Where 64-bit and 32-bit programs find the input method
function Registered([Microsoft.Win32.RegistryView]$view) {
    $key = [Microsoft.Win32.RegistryKey]::OpenBaseKey("ClassesRoot", $view).OpenSubKey($class)
    if ($key) { $key.GetValue("") }
}

if (Test-Path $app) { throw "Jolpai is already installed here" }
$setup = Get-ChildItem "$PSScriptRoot\dist\Jolpai-*-Setup.exe" | Select-Object -First 1
if (-not $setup) { throw "The installer is not built" }

Write-Host "==> Install $($setup.Name) ($([math]::Round($setup.Length / 1MB, 1)) MB)"
$code = RunFor $setup.FullName @("/VERYSILENT", "/SUPPRESSMSGBOXES", "/NORESTART", "/LOG=`"$out\install.log`"") 120
Check "the installer finished (exit code $code)" ($code -eq 0)
Check "64-bit apps find it" ((Registered Registry64) -eq "$app\JolpaiTip.dll")
Check "32-bit apps find it" ((Registered Registry32) -eq "$app\JolpaiTip32.dll")
Start-Sleep 6 # the dictionary and the AI model
$running = @(Get-Process Jolpai -ErrorAction SilentlyContinue | Where-Object { $_.Path -eq "$app\Jolpai.exe" })
Check "Jolpai is running" ($running.Count -eq 1)

foreach ($arch in "x64", "Win32") {
    $log = "$out\installed-$arch.txt"
    $p = Start-Process "$PSScriptRoot\build\$arch\Release\TypingTest.exe" -PassThru -NoNewWindow -RedirectStandardOutput $log
    $null = $p.Handle
    $done = $p.WaitForExit(60000)
    if (-not $done) { Stop-Process -Id $p.Id }
    Check "typing in a $arch program" ($done -and $p.ExitCode -eq 0)
    if (-not $done -or $p.ExitCode -ne 0) { Get-Content $log -Encoding UTF8 }
}

Write-Host "==> Uninstall"
$code = RunFor "$app\unins000.exe" @("/VERYSILENT", "/SUPPRESSMSGBOXES", "/NORESTART") 60
Start-Sleep 3 # the uninstaller finishes from a copy of itself
Check "the uninstaller finished (exit code $code)" ($code -eq 0)
Check "64-bit registration is gone" (-not (Registered Registry64))
Check "32-bit registration is gone" (-not (Registered Registry32))
Check "Jolpai is closed" (-not (Get-Process Jolpai -ErrorAction SilentlyContinue))
$left = @(Get-ChildItem $app -Recurse -File -ErrorAction SilentlyContinue)
Write-Host "Files left until the next restart: $(if ($left) { $left.Name -join ', ' } else { 'none' })"

if ($failed) { throw "The installer check failed" }
Write-Host "All good"
