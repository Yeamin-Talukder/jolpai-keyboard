# Checks the built Jolpai on this Windows: the engine, then real typing in 64-bit and 32-bit programs.
# Registers the input method for the test and removes it after, so it needs an administrator
# PowerShell; meant for CI or a test computer. Pictures and logs go to desktop\windows\build\test.
$ErrorActionPreference = "Stop"
$app = "$PSScriptRoot\dist\Jolpai"
$out = "$PSScriptRoot\build\test"
New-Item -ItemType Directory -Force $out | Out-Null
$failed = $false

function Picture([string]$name) {
    Add-Type -AssemblyName System.Windows.Forms, System.Drawing
    $area = [System.Windows.Forms.SystemInformation]::VirtualScreen
    $bitmap = New-Object System.Drawing.Bitmap $area.Width, $area.Height
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    try {
        $graphics.CopyFromScreen($area.Left, $area.Top, 0, 0, $bitmap.Size)
        $bitmap.Save("$out\$name.png")
    } catch { Write-Host "No picture ($name): $_" } finally { $graphics.Dispose(); $bitmap.Dispose() }
}

Write-Host "==> Engine"
$p = Start-Process "$app\Jolpai.exe" -ArgumentList "--selftest", "`"$out\selftest.txt`"" -PassThru -Wait
Get-Content "$out\selftest.txt" -Encoding UTF8
if ($p.ExitCode -ne 0) { throw "The engine check failed ($($p.ExitCode))" }

Write-Host "==> Register"
$tips = @(@("$env:windir\System32\regsvr32.exe", "$app\JolpaiTip.dll"), @("$env:windir\SysWOW64\regsvr32.exe", "$app\JolpaiTip32.dll"))
$jolpai = $null
try {
    foreach ($t in $tips) {
        $p = Start-Process $t[0] -ArgumentList "/s", "`"$($t[1])`"" -PassThru -Wait
        if ($p.ExitCode -ne 0) { throw "Could not register $($t[1]) ($($p.ExitCode))" }
    }
    $p = Start-Process "$app\Jolpai.exe" -ArgumentList "--enable" -PassThru -Wait
    Write-Host "Added to the language list: exit code $($p.ExitCode)"
    if ($p.ExitCode -ne 0) { $failed = $true }
    $jolpai = Start-Process "$app\Jolpai.exe" -ArgumentList "--background" -PassThru
    Start-Sleep 6 # the dictionary and the AI model

    foreach ($arch in "x64", "Win32") {
        Write-Host "==> Typing in a $arch program"
        $ready = "$out\ready-$arch"
        Remove-Item $ready -ErrorAction SilentlyContinue
        $p = Start-Process "$PSScriptRoot\build\$arch\Release\TypingTest.exe" -ArgumentList "`"$ready`"" -PassThru -NoNewWindow -RedirectStandardOutput "$out\typing-$arch.txt"
        $null = $p.Handle # keeps the exit code readable
        for ($i = 0; $i -lt 600 -and -not $p.HasExited; $i++) {
            if (Test-Path $ready) { Start-Sleep -Milliseconds 300; Picture "typing-$arch"; break }
            Start-Sleep -Milliseconds 100
        }
        if (-not $p.WaitForExit(60000)) { Stop-Process -Id $p.Id; Write-Host "The typing test did not finish"; $failed = $true }
        elseif ($p.ExitCode -ne 0) { $failed = $true }
        Get-Content "$out\typing-$arch.txt" -Encoding UTF8
    }

    Write-Host "==> The Jolpai window"
    $pages = "welcome", "keyboards", "avro", "bijoy", "about"
    for ($i = 0; $i -lt $pages.Count; $i++) {
        Start-Process "$app\Jolpai.exe" -ArgumentList "--page", $i -Wait
        Start-Sleep -Milliseconds 700
        Picture "window-$($pages[$i])"
    }
    if ($jolpai.HasExited) { Write-Host "Jolpai.exe stopped during the test ($($jolpai.ExitCode))"; $failed = $true }
} finally {
    Start-Process "$app\Jolpai.exe" -ArgumentList "--disable" -Wait
    Start-Process "$app\Jolpai.exe" -ArgumentList "--quit" -Wait
    foreach ($t in $tips) { Start-Process $t[0] -ArgumentList "/u", "/s", "`"$($t[1])`"" -Wait }
}
if ($failed) { throw "The Windows check failed" }
Write-Host "All good"
