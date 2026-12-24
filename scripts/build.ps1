param([switch]$Clean, [switch]$Offline)
$ErrorActionPreference = "Stop"
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    $tasks = @("build", "--console=plain")
    if ($Offline) { $tasks += "--offline" }
    if ($Clean) { $tasks = @("clean") + $tasks }
    & .\gradlew.bat @tasks
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed ($LASTEXITCODE)." }
    & python scripts/verify_artifacts.py
    if ($LASTEXITCODE -ne 0) { throw "Artifact checks failed ($LASTEXITCODE)." }
} finally {
    Pop-Location
}
