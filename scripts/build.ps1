param([string]$JavaHome, [switch]$Test)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
. (Join-Path $PSScriptRoot 'java-tools.ps1')
$toolchain = Resolve-GameJava -JavaHome $JavaHome -RequireCompiler
$projectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$buildRoot = Join-Path $projectRoot 'build'
$classDirectory = [System.IO.Path]::GetFullPath((Join-Path $buildRoot 'classes'))
$testDirectory = [System.IO.Path]::GetFullPath((Join-Path $buildRoot 'test-classes'))
foreach ($target in @($classDirectory, $testDirectory)) {
    if (!$target.StartsWith($buildRoot + [System.IO.Path]::DirectorySeparatorChar,
            [System.StringComparison]::OrdinalIgnoreCase)) { throw 'Build output escaped the project.' }
    if (Test-Path -LiteralPath $target) { Remove-Item -LiteralPath $target -Recurse -Force }
    New-Item -ItemType Directory -Path $target -Force | Out-Null
}
$sourceFiles = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'src') -Filter '*.java' -Recurse |
    ForEach-Object { $_.FullName })
Write-Host ('Compiling Java 21 sources with ' + $toolchain.Home)
& $toolchain.Javac --release 21 -encoding UTF-8 -d $classDirectory @sourceFiles
if ($LASTEXITCODE -ne 0) { throw 'Source compilation failed.' }
Copy-Item -LiteralPath (Join-Path $projectRoot 'src\res') -Destination (Join-Path $classDirectory 'res') -Recurse
$distDirectory = Join-Path $projectRoot 'dist'
New-Item -ItemType Directory -Path $distDirectory -Force | Out-Null
$jarFile = Join-Path $distDirectory 'KingdomOfLight.jar'
& $toolchain.Jar --create --file $jarFile --main-class core.Main -C $classDirectory .
if ($LASTEXITCODE -ne 0) { throw 'JAR packaging failed.' }
if ($Test) {
    $testSources = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'tests') -Filter '*.java' -Recurse |
        ForEach-Object { $_.FullName })
    & $toolchain.Javac --release 21 -encoding UTF-8 -cp $classDirectory -d $testDirectory @testSources
    if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
    foreach ($productionClasspath in @($classDirectory, $jarFile)) {
        Write-Host ('Running acceptance checks against ' + $productionClasspath)
        $classpath = $productionClasspath + [System.IO.Path]::PathSeparator + $testDirectory
        & $toolchain.Java '-ea' '-Djava.awt.headless=true' -cp $classpath tests.HeroAcceptanceTest
        if ($LASTEXITCODE -ne 0) { throw 'Acceptance checks failed.' }
    }
}
Write-Host ('Ready: ' + $jarFile)

