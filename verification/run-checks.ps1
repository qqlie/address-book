$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
Push-Location $projectRoot
try {
    if (-not $env:JAVA_HOME) {
        $env:JAVA_HOME = Join-Path $env:USERPROFILE '.jdks\openjdk-27.0.1'
    }
    $java = Join-Path $env:JAVA_HOME 'bin\java.exe'
    $javac = Join-Path $env:JAVA_HOME 'bin\javac.exe'
    if (-not (Test-Path $javac)) { throw 'Set JAVA_HOME to the installed JDK directory.' }
    & .\mvnw.cmd -q compile
    if ($LASTEXITCODE -ne 0) { throw 'Maven compilation failed.' }
    $fxPattern = Join-Path $env:USERPROFILE '.m2\repository\org\openjfx\javafx-*\21.0.6\*-win.jar'
    $fxJars = (Get-ChildItem $fxPattern).FullName -join ';'
    New-Item -ItemType Directory -Path target\verification -Force | Out-Null
    & $javac -encoding UTF-8 --module-path $fxJars --add-modules javafx.controls,javafx.fxml,javafx.media -cp target\classes -d target\verification verification\LabsSmokeCheck.java
    if ($LASTEXITCODE -ne 0) { throw 'Verification compilation failed.' }
    & $java --enable-native-access=javafx.graphics,javafx.media --module-path $fxJars --add-modules javafx.controls,javafx.fxml,javafx.media -cp 'target\classes;target\verification' com.example.demo.LabsSmokeCheck samples\flower.mp4
    if ($LASTEXITCODE -ne 0) { throw 'Verification failed.' }
} finally {
    Pop-Location
}
