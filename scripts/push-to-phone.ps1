param(
    [switch]$NoBuild,
    [switch]$Release,
    [switch]$CleanInstall,
    [string]$DeviceId = ""
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

# 1. Resolve JDK 21 (required by Gradle 8.10.2)
$JdkCandidates = @(@(
    (Join-Path $env:USERPROFILE ".gradle\jdks\jetbrains_s_r_o_-21-amd64-windows.2"),
    $env:JAVA_HOME
) | Where-Object { $_ -and (Test-Path (Join-Path $_ "bin\java.exe")) })

if ($JdkCandidates.Count -gt 0) {
    $env:JAVA_HOME = $JdkCandidates[0]
} else {
    $AutoJdk = Get-ChildItem -Path (Join-Path $env:USERPROFILE ".gradle\jdks") -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -match "21" } |
        Select-Object -First 1
    if ($AutoJdk) {
        $env:JAVA_HOME = $AutoJdk.FullName
    }
}
Write-Host "Using JAVA_HOME: $env:JAVA_HOME" -ForegroundColor DarkGray

# 2. Resolve Android SDK & adb
$SdkPath = if ($env:ANDROID_HOME -and (Test-Path $env:ANDROID_HOME)) {
    $env:ANDROID_HOME
} else {
    Join-Path $env:LOCALAPPDATA "Android\Sdk"
}
$env:ANDROID_HOME = $SdkPath
$Adb = Join-Path $SdkPath "platform-tools\adb.exe"

if (-not (Test-Path $Adb)) {
    Write-Host "ERROR: adb.exe not found at $Adb" -ForegroundColor Red
    exit 1
}

# 3. Build APK unless -NoBuild was passed
$VariantTask = if ($Release) { "assembleRelease" } else { "assembleDebug" }
$ApkPath = if ($Release) {
    Join-Path $ProjectRoot "app\build\outputs\apk\release\app-release.apk"
} else {
    Join-Path $ProjectRoot "app\build\outputs\apk\debug\app-debug.apk"
}

if (-not $NoBuild) {
    Write-Host "`n[1/3] Building $VariantTask..." -ForegroundColor Cyan
    & .\gradlew.bat $VariantTask --no-daemon
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Build failed." -ForegroundColor Red
        exit $LASTEXITCODE
    }
}

if (-not (Test-Path $ApkPath)) {
    Write-Host "ERROR: APK not found at $ApkPath. Run without -NoBuild first." -ForegroundColor Red
    exit 1
}

# 4. Check ADB device & install
$AdbPrefix = @()
if ($DeviceId) {
    $AdbPrefix = @("-s", $DeviceId)
}

Write-Host "`n[2/3] Waiting for phone over ADB (make sure USB debugging is unlocked)..." -ForegroundColor Cyan
& $Adb @AdbPrefix wait-for-device
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Could not connect to device via ADB." -ForegroundColor Red
    exit $LASTEXITCODE
}

if ($CleanInstall) {
    Write-Host "Uninstalling existing com.martin.fitness before clean install..." -ForegroundColor Yellow
    & $Adb @AdbPrefix uninstall com.martin.fitness | Out-Null
}

Write-Host "Installing $(Split-Path -Leaf $ApkPath)..." -ForegroundColor Cyan
$InstallOutput = & $Adb @AdbPrefix install -r $ApkPath 2>&1 | Out-String
Write-Host $InstallOutput.Trim()
if ($LASTEXITCODE -ne 0) {
    if ($InstallOutput -match "INSTALL_FAILED_UPDATE_INCOMPATIBLE") {
        Write-Host "`nSignature mismatch with the version currently on your phone." -ForegroundColor Yellow
        Write-Host "1. Open Martin 2.0 on your phone -> Settings -> Export JSON Backup." -ForegroundColor Yellow
        Write-Host "2. Run: push-to-phone.bat -CleanInstall" -ForegroundColor Yellow
        Write-Host "3. Re-import your JSON backup. Future updates will install cleanly without uninstalling." -ForegroundColor Yellow
    } else {
        Write-Host "ERROR: ADB install failed." -ForegroundColor Red
    }
    exit $LASTEXITCODE
}

# 5. Launch Martin 2.0
Write-Host "`n[3/3] Launching Martin 2.0..." -ForegroundColor Cyan
& $Adb @AdbPrefix shell am start -n com.martin.fitness/.MainActivity
if ($LASTEXITCODE -ne 0) {
    Write-Host "WARNING: Installed, but failed to auto-launch activity." -ForegroundColor Yellow
} else {
    Write-Host "`nDone! Martin 2.0 is running on your phone." -ForegroundColor Green
}
