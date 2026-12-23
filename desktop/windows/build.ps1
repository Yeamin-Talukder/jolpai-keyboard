# Builds Jolpai for Windows into desktop\windows\dist\Jolpai, and the installer when Inno Setup is there.
#
#   desktop\windows\build.ps1                  the engine, the app and the installer
#   desktop\windows\build.ps1 -SkipEngine      uses the JolpaiEngine.dll already built
#
# Needs Visual Studio 2022 (or its Build Tools) with "Desktop development with C++", and the JDK of
# the Android build. The engine alone can also be built on a Mac or Linux.
param([switch]$SkipEngine)
$ErrorActionPreference = "Stop"

$here = $PSScriptRoot
$root = (Resolve-Path "$here\..\..").Path
$build = "$here\build"
$dist = "$here\dist"
$app = "$dist\Jolpai"

function Run([string]$program, [string[]]$arguments) {
    & $program @arguments
    if ($LASTEXITCODE -ne 0) { throw "$program failed ($LASTEXITCODE)" }
}

if (-not $SkipEngine) {
    Write-Host "==> Engine (Kotlin/Native): JolpaiEngine.dll"
    Push-Location $root
    try { Run "$root\gradlew.bat" @("-q", ":desktop-engine:linkReleaseSharedMingwX64") } finally { Pop-Location }
}
$engine = "$root\desktop\engine\build\bin\mingwX64\releaseShared\JolpaiEngine.dll"
if (-not (Test-Path $engine)) { throw "JolpaiEngine.dll is not built: $engine" }

Write-Host "==> App and input method (C++)"
foreach ($arch in "x64", "Win32") {
    Run "cmake" @("-S", $here, "-B", "$build\$arch", "-A", $arch)
    Run "cmake" @("--build", "$build\$arch", "--config", "Release", "--parallel")
}

Write-Host "==> Files"
if (Test-Path $app) { Remove-Item $app -Recurse }
New-Item -ItemType Directory -Force "$app\engine\avro", "$app\engine\bn", "$app\engine\lm" | Out-Null
Copy-Item "$build\x64\Release\Jolpai.exe", "$build\x64\Release\JolpaiTip.dll", "$build\Win32\Release\JolpaiTip32.dll", $engine $app
Copy-Item "$root\LICENSE" "$app\LICENSE.txt"
Copy-Item "$root\NOTICE" "$app\NOTICE.txt"

# Bangla only, the same files as Jolpai for Mac (desktop/macos/build.sh), with their licence notices.
Copy-Item "$root\bangla-engine\src\main\resources\avro\*" "$app\engine\avro"
$bn = "$root\suggestion-engine\src\main\resources\bn"
foreach ($name in "bangla-words.txt", "bangla-frequency.tsv", "bangla-nextwords.tsv", "bangla-trigrams.tsv", "avro-patterns.tsv",
                  "common-suffix-patterns.txt", "riti-autocorrect.json", "riti-suffix.json", "NOTICE.txt") {
    Copy-Item "$bn\$name" "$app\engine\bn"
}
Copy-Item "$bn\LICENSE-*" "$app\engine\bn"
$lm = "$root\suggestion-engine\src\main\resources\lm"
Copy-Item "$lm\bn.nwp.bin", "$lm\CC-BY-SA-4.0.txt" "$app\engine\lm"
Copy-Item "$lm\NOTICE*" "$app\engine\lm"

$size = [math]::Round((Get-ChildItem $app -Recurse -File | Measure-Object Length -Sum).Sum / 1MB, 1)
Write-Host "Built $app ($size MB)"

$iscc = @("${env:ProgramFiles(x86)}\Inno Setup 6\ISCC.exe", "$env:ProgramFiles\Inno Setup 6\ISCC.exe") | Where-Object { Test-Path $_ } | Select-Object -First 1
if ($iscc) {
    Write-Host "==> Installer"
    $version = (Select-String -Path "$here\CMakeLists.txt" -Pattern 'JOLPAI_VERSION "([^"]+)"').Matches[0].Groups[1].Value
    Run $iscc @("/Qp", "/DVersion=$version", "$here\installer\Jolpai.iss")
    Get-ChildItem "$dist\*.exe" | ForEach-Object { Write-Host "Built $($_.FullName)" }
} else {
    Write-Host "Inno Setup 6 isn't installed, so no installer was made (https://jrsoftware.org)."
}
