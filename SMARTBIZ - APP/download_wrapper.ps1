$ErrorActionPreference = "Stop"
$wrapperDir = "gradle\wrapper"
New-Item -ItemType Directory -Force -Path $wrapperDir

Invoke-WebRequest -Uri "https://raw.githubusercontent.com/gradle/gradle/master/gradlew" -OutFile "gradlew"
Invoke-WebRequest -Uri "https://raw.githubusercontent.com/gradle/gradle/master/gradlew.bat" -OutFile "gradlew.bat"
Invoke-WebRequest -Uri "https://raw.githubusercontent.com/gradle/gradle/master/gradle/wrapper/gradle-wrapper.jar" -OutFile "$wrapperDir\gradle-wrapper.jar"

$properties = @"
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.5-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
"@

Set-Content -Path "$wrapperDir\gradle-wrapper.properties" -Value $properties
Write-Host "Wrapper generated."
