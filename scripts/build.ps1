$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$OutDir = Join-Path $ProjectRoot "out"
$Javac = Join-Path (Resolve-JdkBin) "javac.exe"

if (Test-Path $OutDir) {
    Remove-Item -Recurse -Force $OutDir
}
New-Item -ItemType Directory -Path $OutDir | Out-Null

$SourceFiles = Get-ChildItem -Path (Join-Path $ProjectRoot "src"), (Join-Path $ProjectRoot "test") -Filter "*.java" -Recurse |
    ForEach-Object { $_.FullName }

& $Javac -encoding UTF-8 -d $OutDir @SourceFiles
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}
Write-Host "Compiled $($SourceFiles.Count) Java source files into $OutDir"
