function Resolve-JdkBin {
    $javacCmd = Get-Command javac -ErrorAction SilentlyContinue
    if ($javacCmd) {
        return Split-Path -Parent $javacCmd.Source
    }
    $adoptium = Get-ChildItem "C:\Program Files\Eclipse Adoptium\jdk-21*" -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending | Select-Object -First 1
    if ($adoptium) {
        return Join-Path $adoptium.FullName "bin"
    }
    throw "JDK 21 (javac/java) not found. Ensure Eclipse Temurin JDK 21 is installed or on PATH."
}
