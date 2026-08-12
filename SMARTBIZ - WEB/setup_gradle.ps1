$ErrorActionPreference = "Stop"
$gradleUrl = "https://services.gradle.org/distributions/gradle-8.5-bin.zip"
$zipFile = "gradle-8.5-bin.zip"
$extractPath = ".gradle_local"

if (!(Test-Path $extractPath)) {
    Write-Host "Downloading Gradle..."
    Invoke-WebRequest -Uri $gradleUrl -OutFile $zipFile
    Write-Host "Extracting Gradle..."
    Expand-Archive -Path $zipFile -DestinationPath $extractPath -Force
    Remove-Item $zipFile
}

Write-Host "Running Gradle Wrapper generation..."
& ".\$extractPath\gradle-8.5\bin\gradle.bat" wrapper

Write-Host "Done."
