$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "C:\Android\jdk-17"
$env:ANDROID_HOME = "C:\Android\sdk"
$env:ANDROID_SDK_ROOT = "C:\Android\sdk"
$env:PATH = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:PATH"

Set-Location "e:\YTBmod"
.\gradlew.bat testDebugUnitTest assembleRelease --no-daemon
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Copy-Item "e:\YTBmod\app\build\outputs\apk\release\app-release.apk" "e:\YTBmod\AnhYTB-v2.3.2.apk" -Force

# Update releases folder for GitHub (keep only latest APK to keep repo light)
Get-ChildItem "e:\YTBmod\releases\*.apk" -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item "e:\YTBmod\AnhYTB-v2.3.2.apk" "e:\YTBmod\releases\AnhYTB-v2.3.2.apk" -Force

$netDir = "\\172.18.3.189\3in1-K\KT\APP"
if (Test-Path $netDir) {
    Copy-Item "e:\YTBmod\AnhYTB-v2.3.2.apk" $netDir -Force
    Write-Host "Da chep thanh cong vao: $netDir\AnhYTB-v2.3.2.apk"
}
Write-Host "Build thanh cong! File APK Release da ky: e:\YTBmod\AnhYTB-v2.3.2.apk"
