$ErrorActionPreference = "Stop"
$repoRoot = Split-Path -Parent $PSScriptRoot
$release = Invoke-RestMethod "https://services.gradle.org/versions/current"
if (-not $release.current -or -not $release.final -or $release.broken -or
    $release.checksum -notmatch '^[a-f0-9]{64}$' -or $release.wrapperChecksum -notmatch '^[a-f0-9]{64}$') {
    throw "Expected a stable Gradle release with published checksums."
}
Push-Location $repoRoot
try {
    $properties = Get-Content gradle/wrapper/gradle-wrapper.properties
    if ($properties -contains "distributionUrl=https\://services.gradle.org/distributions/gradle-$($release.version)-bin.zip" -and
        $properties -contains "distributionSha256Sum=$($release.checksum)" -and
        (Get-FileHash gradle/wrapper/gradle-wrapper.jar -Algorithm SHA256).Hash -eq $release.wrapperChecksum) {
        Write-Host "Verified Gradle $($release.version). Already current."
        return
    }
    $argsWrapper = @("wrapper", "--gradle-version", $release.version, "--distribution-type", "bin",
                     "--gradle-distribution-sha256-sum", $release.checksum, "--network-timeout", "60000",
                     "--retries", "2", "--retry-back-off-ms", "500")
    # The second pass regenerates the launcher scripts with the new Gradle distribution.
    foreach ($pass in 1..2) {
        & .\gradlew.bat @argsWrapper
        if ($LASTEXITCODE -ne 0) { throw "Wrapper update failed on pass $pass." }
    }
    if ((Get-FileHash gradle/wrapper/gradle-wrapper.jar -Algorithm SHA256).Hash -ne $release.wrapperChecksum) {
        throw "Gradle wrapper JAR does not match the official checksum."
    }
    Write-Host "Verified Gradle $($release.version)."
} finally { Pop-Location }
