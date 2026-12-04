param([string]$JavaHome, [switch]$Rebuild)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'java-tools.ps1')
$toolchain = Resolve-GameJava -JavaHome $JavaHome
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$jarFile = Join-Path $projectRoot 'dist\KingdomOfLight.jar'
if ($Rebuild -or !(Test-Path -LiteralPath $jarFile -PathType Leaf)) {
    & (Join-Path $PSScriptRoot 'build.ps1') -JavaHome $toolchain.Home
}
& $toolchain.Java -jar $jarFile
if ($LASTEXITCODE -ne 0) { throw 'The game exited with an error.' }

