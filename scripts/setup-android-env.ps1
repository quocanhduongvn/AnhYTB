$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$rootDir = "C:\Android"
$jdkDir = Join-Path $rootDir "jdk-17"
$sdkDir = Join-Path $rootDir "sdk"
$cmdlineLatest = Join-Path $sdkDir "cmdline-tools\latest"
$gradleRoot = Join-Path $rootDir "gradle"
$gradleDir = Join-Path $gradleRoot "gradle-8.10.2"
$tmpDir = Join-Path $rootDir "tmp"

New-Item -ItemType Directory -Force -Path $rootDir, $sdkDir, $gradleRoot, $tmpDir | Out-Null

# 1. Eclipse Temurin JDK 17
if (-not (Test-Path (Join-Path $jdkDir "bin\java.exe"))) {
    Write-Host "[1/4] Downloading Eclipse Temurin JDK 17..."
    $jdkZip = Join-Path $tmpDir "temurin-jdk17.zip"
    $jdkUrl = "https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse?project=jdk"
    Invoke-WebRequest -Uri $jdkUrl -OutFile $jdkZip -UseBasicParsing
    Write-Host "[1/4] Extracting JDK 17..."
    $extractTmp = Join-Path $tmpDir "jdk_extract"
    if (Test-Path $extractTmp) { Remove-Item -Recurse -Force $extractTmp }
    Expand-Archive -Path $jdkZip -DestinationPath $extractTmp -Force
    $inner = Get-ChildItem -Path $extractTmp -Directory | Select-Object -First 1
    if (Test-Path $jdkDir) { Remove-Item -Recurse -Force $jdkDir }
    Move-Item -Path $inner.FullName -Destination $jdkDir
    Remove-Item -Force $jdkZip
    Remove-Item -Recurse -Force $extractTmp
}
Write-Host "[1/4] JDK 17 ready at $jdkDir"

# 2. Android SDK Command-Line Tools
if (-not (Test-Path (Join-Path $cmdlineLatest "bin\sdkmanager.bat"))) {
    Write-Host "[2/4] Downloading Android SDK Command-Line Tools..."
    $cmdZip = Join-Path $tmpDir "cmdline-tools.zip"
    $cmdUrl = "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"
    Invoke-WebRequest -Uri $cmdUrl -OutFile $cmdZip -UseBasicParsing
    Write-Host "[2/4] Extracting Android Command-Line Tools..."
    $extractCmd = Join-Path $tmpDir "cmd_extract"
    if (Test-Path $extractCmd) { Remove-Item -Recurse -Force $extractCmd }
    Expand-Archive -Path $cmdZip -DestinationPath $extractCmd -Force
    New-Item -ItemType Directory -Force -Path (Join-Path $sdkDir "cmdline-tools") | Out-Null
    if (Test-Path $cmdlineLatest) { Remove-Item -Recurse -Force $cmdlineLatest }
    Move-Item -Path (Join-Path $extractCmd "cmdline-tools") -Destination $cmdlineLatest
    Remove-Item -Force $cmdZip
    Remove-Item -Recurse -Force $extractCmd
}
Write-Host "[2/4] Command-Line Tools ready at $cmdlineLatest"

# 3. Install Android SDK packages
$env:JAVA_HOME = $jdkDir
$env:ANDROID_HOME = $sdkDir
$env:ANDROID_SDK_ROOT = $sdkDir
$env:PATH = "$jdkDir\bin;$cmdlineLatest\bin;$env:PATH"

$sdkManager = Join-Path $cmdlineLatest "bin\sdkmanager.bat"
Write-Host "[3/4] Accepting Android SDK licenses and installing platform-tools, android-35, build-tools 35.0.0..."
$yesStream = ("y`n" * 30)
$yesStream | & $sdkManager "--sdk_root=$sdkDir" "--licenses" | Out-Null
& $sdkManager "--sdk_root=$sdkDir" "platform-tools" "platforms;android-35" "build-tools;35.0.0"
if ($LASTEXITCODE -ne 0) {
    throw "sdkmanager failed with exit code $LASTEXITCODE"
}
Write-Host "[3/4] Android SDK packages installed."

# 4. Gradle 8.10.2
if (-not (Test-Path (Join-Path $gradleDir "bin\gradle.bat"))) {
    Write-Host "[4/4] Downloading Gradle 8.10.2..."
    $gradleZip = Join-Path $tmpDir "gradle-8.10.2-bin.zip"
    Invoke-WebRequest -Uri "https://services.gradle.org/distributions/gradle-8.10.2-bin.zip" -OutFile $gradleZip -UseBasicParsing
    Write-Host "[4/4] Extracting Gradle 8.10.2..."
    Expand-Archive -Path $gradleZip -DestinationPath $gradleRoot -Force
    Remove-Item -Force $gradleZip
}
Write-Host "[4/4] Gradle 8.10.2 ready at $gradleDir"

# 5. Write local.properties in workspace
$localProps = "sdk.dir=C\:\\Android\\sdk"
Set-Content -Path "e:\YTBmod\local.properties" -Value $localProps -Encoding ASCII
Write-Host "ALL DONE! JAVA_HOME=$jdkDir | ANDROID_HOME=$sdkDir | GRADLE=$gradleDir"
