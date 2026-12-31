[CmdletBinding()]
param(
    [string]$Apk = '',
    [string]$Adb = ''
)

$ErrorActionPreference = 'Stop'

if ([string]::IsNullOrEmpty($Apk)) {
    $Apk = Join-Path $PSScriptRoot 'out\nekowear-1.2fix.apk'
}

if ([string]::IsNullOrEmpty($Adb)) {
    $found = Get-Command adb -ErrorAction SilentlyContinue
    if ($found) {
        $Adb = $found.Source
    } elseif (Test-Path 'D:\harness\android-tools\platform-tools\adb.exe') {
        $Adb = 'D:\harness\android-tools\platform-tools\adb.exe'
    } else {
        throw "adb not found. Pass -Adb <path-to-adb.exe>."
    }
} elseif (-not (Test-Path $Adb)) {
    throw "adb not found: $Adb"
}
if (-not (Test-Path $Apk)) {
    throw "APK not found: $Apk"
}

$deviceLines = @(& $Adb devices | Select-Object -Skip 1 | Where-Object { $_ -match "`tdevice$" })
if ($deviceLines.Count -eq 0) {
    $unauthorized = @(& $Adb devices | Select-Object -Skip 1 | Where-Object { $_ -match 'unauthorized' })
    if ($unauthorized.Count -gt 0) {
        throw 'Watch is unauthorized. Tap "Allow USB debugging" on the watch, then rerun.'
    }
    throw 'No authorized watch found. Connect USB and enable USB debugging.'
}
if ($deviceLines.Count -gt 1) {
    throw 'More than one device is connected. Disconnect the others or edit the script to add -s <serial>.'
}

Write-Host 'Installing APK...'
$installOutput = & $Adb install -r $Apk 2>&1
$installOutput | ForEach-Object { Write-Host $_ }
if ($LASTEXITCODE -ne 0 -or ($installOutput -join "`n") -notmatch 'Success') {
    throw 'APK installation failed. If a different-signature version is installed, uninstall it first (after exiting Device Owner).'
}

$policy = (& $Adb shell dumpsys device_policy 2>$null | Out-String)
$ownerActive = [regex]::IsMatch(
    $policy,
    'Device Owner:[\s\S]*?admin=ComponentInfo\{com\.btguard\.watch/com\.btguard\.watch\.AdminReceiver\}'
)
if (-not $ownerActive) {
    Write-Host 'Activating Device Owner...'
    $dpmOutput = @(& $Adb shell dpm set-device-owner com.btguard.watch/.AdminReceiver 2>&1)
    $dpmOutput | ForEach-Object { Write-Host $_ }
    if (($dpmOutput -join "`n") -notmatch 'Success') {
        throw 'Device Owner activation failed. The watch must have no accounts and no other device owner. Remove accounts/previous owner and retry.'
    }
} else {
    Write-Host 'Device Owner already active.'
}

$service = 'com.btguard.watch/com.btguard.watch.AppWatchService'
$enabled = (& $Adb shell settings get secure enabled_accessibility_services 2>$null | Out-String).Trim()
if ($enabled -eq 'null') {
    $enabled = ''
}
if ($enabled -notmatch [regex]::Escape($service)) {
    if ($enabled.Length -eq 0) {
        $newValue = $service
    } else {
        $newValue = $enabled + ':' + $service
    }
    Write-Host 'Enabling accessibility service...'
    & $Adb shell settings put secure enabled_accessibility_services $newValue | Out-Null
}
& $Adb shell settings put secure accessibility_enabled 1 | Out-Null

Write-Host 'Starting NekoWear...'
& $Adb shell am start -n com.btguard.watch/.MainActivity | Out-Host
Write-Host 'Done. Open NekoWear from the app list, then hold the "Bluetooth disconnected" text for the configured duration.'
