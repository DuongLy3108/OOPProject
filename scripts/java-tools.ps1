function Resolve-GameJava {
    param([string]$JavaHome, [switch]$RequireCompiler)
    $candidateHomes = [System.Collections.Generic.List[string]]::new()
    if ($JavaHome) {
        $candidateHomes.Add($JavaHome)
    } else {
        if ($env:JAVA_HOME) { $candidateHomes.Add($env:JAVA_HOME) }
        foreach ($name in @('javac.exe', 'java.exe')) {
            $command = Get-Command $name -ErrorAction SilentlyContinue
            if ($command) { $candidateHomes.Add((Split-Path (Split-Path $command.Source -Parent) -Parent)) }
        }
        # Also discover common IDE-bundled JDKs, without changing global settings.
        foreach ($drive in Get-PSDrive -PSProvider FileSystem) {
            $candidateHomes.Add((Join-Path $drive.Root 'androidstudio\jbr'))
            $candidateHomes.Add((Join-Path $drive.Root 'Program Files\Android\Android Studio\jbr'))
        }
        foreach ($jdkRoot in @((Join-Path $env:USERPROFILE '.jdks'),
                (Join-Path $env:ProgramFiles 'Java'),
                (Join-Path $env:ProgramFiles 'Eclipse Adoptium'),
                (Join-Path $env:ProgramFiles 'Microsoft'))) {
            if (Test-Path -LiteralPath $jdkRoot -PathType Container) {
                foreach ($directory in Get-ChildItem -LiteralPath $jdkRoot -Directory) {
                    $candidateHomes.Add($directory.FullName)
                }
            }
        }
    }
    foreach ($candidate in $candidateHomes | Select-Object -Unique) {
        $javaPath = Join-Path $candidate 'bin\java.exe'
        $javacPath = Join-Path $candidate 'bin\javac.exe'
        $jarPath = Join-Path $candidate 'bin\jar.exe'
        if (!(Test-Path -LiteralPath $javaPath -PathType Leaf)) { continue }
        if ($RequireCompiler -and (!(Test-Path -LiteralPath $javacPath -PathType Leaf) -or
                !(Test-Path -LiteralPath $jarPath -PathType Leaf))) { continue }
        $versionOutput = (& $javaPath --version 2>&1 | Out-String)
        if ($LASTEXITCODE -ne 0 -or $versionOutput -notmatch '(?:openjdk|java)\s+(\d+)') { continue }
        if ([int]$Matches[1] -lt 21) { continue }
        return [pscustomobject]@{ Home = $candidate; Java = $javaPath; Javac = $javacPath; Jar = $jarPath }
    }
    throw 'Java 21 or newer is required. Set JAVA_HOME or pass -JavaHome with a JDK folder.'
}

