[CmdletBinding(SupportsShouldProcess)]
param(
    [ValidateSet("prepare", "github", "modrinth", "curseforge", "all")]
    [string]$Target = "prepare",

    [ValidateSet("all", "fabric", "forge", "neoforge")]
    [string]$Loader = "all",

    [ValidateSet("alpha", "beta", "release")]
    [string]$Channel = "release",

    [ValidateSet("1.20.1", "1.21.1", "26.4.1")]
    [string]$Minecraft = "1.21.1",

    [switch]$Upload
)

$ErrorActionPreference = "Stop"
if (($Minecraft -eq "1.20.1" -and $Loader -eq "neoforge") -or
    ($Minecraft -ne "1.20.1" -and $Loader -eq "forge")) {
    throw "Minecraft 1.20.1 uses Forge. Later versions use NeoForge."
}
if ($Target -ne "prepare" -and -not $Upload) {
    throw "Pass -Upload to dispatch a publishing run, or use -Target prepare."
}
if ($Target -eq "prepare" -and $Upload) {
    throw "Choose github, modrinth, curseforge, or all with -Upload."
}
if (-not $PSCmdlet.ShouldProcess("Minecraft $Minecraft, $Loader, $Target ($Channel)", "Dispatch publish.yml on remote main")) {
    return
}
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    throw "Install GitHub CLI and sign in, or dispatch Prepare or publish from GitHub Actions."
}

$repository = "BareMinimumStudios/root-and-remedy"
$Target = $Target.ToLowerInvariant()
$Loader = $Loader.ToLowerInvariant()
$Channel = $Channel.ToLowerInvariant()
& gh workflow run publish.yml --repo $repository --ref main -f "target=$Target" -f "loader=$Loader" -f "channel=$Channel" -f "minecraft=$Minecraft"
if ($LASTEXITCODE -ne 0) {
    throw "GitHub did not accept the workflow dispatch."
}
Write-Host "Dispatched $Target. See https://github.com/$repository/actions/workflows/publish.yml"
