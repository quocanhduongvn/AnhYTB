param(
    [string]$Changelog = "Cập nhật trực tiếp trong app (In-App Updater), phát Danh sách phát kênh & tăng tốc tải"
)

$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "C:\Android\jdk-17"
$env:ANDROID_HOME = "C:\Android\sdk"
$env:ANDROID_SDK_ROOT = "C:\Android\sdk"
$env:PATH = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:PATH"

Set-Location "e:\YTBmod"

# Đọc tự động versionCode & versionName từ app/build.gradle.kts
$gradleText = Get-Content "e:\YTBmod\app\build.gradle.kts" -Raw
$versionCode = [int]([regex]::Match($gradleText, 'versionCode\s*=\s*(\d+)').Groups[1].Value)
$versionName = [regex]::Match($gradleText, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
$apkFileName = "AnhYTB-v$versionName.apk"

.\gradlew.bat testDebugUnitTest assembleRelease --no-daemon
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$localApk = "e:\YTBmod\$apkFileName"
Copy-Item "e:\YTBmod\app\build\outputs\apk\release\app-release.apk" $localApk -Force

# Cập nhật thư mục releases/ cho GitHub & tự sinh releases/version.json cho In-App Updater
New-Item -ItemType Directory -Force -Path "e:\YTBmod\releases" | Out-Null
Get-ChildItem "e:\YTBmod\releases\*.apk" -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item $localApk "e:\YTBmod\releases\$apkFileName" -Force

$versionObj = [ordered]@{
    versionCode = $versionCode
    versionName = $versionName
    apkUrl      = "https://github.com/quocanhduongvn/AnhYTB/raw/main/releases/$apkFileName"
    changelog   = $Changelog
}
$versionJson = $versionObj | ConvertTo-Json -Depth 3
[System.IO.File]::WriteAllText("e:\YTBmod\releases\version.json", $versionJson, (New-Object System.Text.UTF8Encoding $false))

$netDir = "\\172.18.3.189\3in1-K\KT\APP"
if (Test-Path $netDir) {
    Copy-Item $localApk $netDir -Force
    Write-Host "Da chep thanh cong vao: $netDir\$apkFileName"
}
Write-Host "Build thanh cong! File APK Release da ky: $localApk (versionCode=$versionCode)"
