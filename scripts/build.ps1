param(
    [switch]$Clean,
    [switch]$Offline,
    [string]$Version = "",
    [ValidateSet("1.20.1", "1.21.1", "26.4.1")]
    [string]$Minecraft = "1.21.1"
)
$ErrorActionPreference = "Stop"
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    $tasks = @("-PminecraftTarget=$Minecraft", "check", "build", "--console=plain")
    $verify = @("scripts/verify_artifacts.py", "--minecraft", $Minecraft)
    if ($Version) {
        $tasks += "-Pmod_version=$Version"
        $verify += "--version=$Version"
    }
    & python @verify --check
    if ($LASTEXITCODE -ne 0) { throw "Release metadata check failed." }
    if ($Offline) { $tasks += "--offline" }
    if ($Clean) { $tasks = @("clean") + $tasks }
    & .\gradlew.bat @tasks
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed ($LASTEXITCODE)." }
    & python @verify
    if ($LASTEXITCODE -ne 0) { throw "Artifact checks failed ($LASTEXITCODE)." }
} finally {
    Pop-Location
}
