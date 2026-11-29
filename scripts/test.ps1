$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

& (Join-Path $PSScriptRoot "build.ps1")
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$OutDir = Join-Path $ProjectRoot "out"
$Java = Join-Path (Resolve-JdkBin) "java.exe"

& $Java -cp $OutDir com.logitrack.test.LogiTrackTestSuite
exit $LASTEXITCODE
