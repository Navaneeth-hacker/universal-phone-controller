# Universal Phone Controller - Windows 10/11 Setup Script
param(
    [switch]$SkipApk,
    [switch]$SkipFirewall
)

$ErrorActionPreference = "Stop"
$Dir = Split-Path -Parent $MyInvocation.MyCommand.Path
$ReceiverExe = Join-Path $Dir "receiver\touchport-receiver.exe"
$ApkPath = Join-Path $Dir "android\app\build\outputs\apk\release\app-release.apk"
$ProfilesJson = Join-Path $Dir "minecraft-profile.json"
$Repo = "Navaneeth-hacker/universal-phone-controller"

Write-Host "=== 1/4 Setting up Windows Receiver ===" -ForegroundColor Cyan
if (-not (Test-Path $ReceiverExe)) {
    if (Get-Command gcc -ErrorAction SilentlyContinue) {
        Write-Host "Compiling touchport-receiver.exe with gcc..."
        & gcc -O2 -Wall -Wextra -o $ReceiverExe (Join-Path $Dir "receiver\touchport-receiver-win.c") -lws2_32 -luser32
    } elseif (Get-Command cl -ErrorAction SilentlyContinue) {
        Write-Host "Compiling touchport-receiver.exe with MSVC cl..."
        & cl /O2 /Fe:$ReceiverExe (Join-Path $Dir "receiver\touchport-receiver-win.c") ws2_32.lib user32.lib
    } else {
        Write-Host "No C compiler found; downloading prebuilt touchport-receiver.exe from GitHub Releases..."
        $rel = Invoke-RestMethod "https://api.github.com/repos/$Repo/releases/latest"
        $asset = $rel.assets | Where-Object { $_.name -eq "touchport-receiver.exe" } | Select-Object -First 1
        if (-not $asset) { throw "touchport-receiver.exe not found in latest release. Install MSYS2/MinGW or build from receiver/touchport-receiver-win.c." }
        Invoke-WebRequest -Uri $asset.browser_download_url -OutFile $ReceiverExe
    }
}

Write-Host "=== 2/4 Checking ADB (Android Platform Tools) ===" -ForegroundColor Cyan
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) {
    $LocalSdkAdb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools"
    $ToolsDir = Join-Path $Dir "platform-tools"
    if (Test-Path (Join-Path $LocalSdkAdb "adb.exe")) {
        $env:PATH = "$LocalSdkAdb;$env:PATH"
    } elseif (-not (Test-Path (Join-Path $ToolsDir "adb.exe"))) {
        Write-Host "Downloading official Android platform-tools (adb.exe)..."
        $Zip = Join-Path $env:TEMP "platform-tools-win.zip"
        Invoke-WebRequest -Uri "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" -OutFile $Zip
        Expand-Archive -Path $Zip -DestinationPath $Dir -Force
        Remove-Item $Zip -Force
    }
    if (Test-Path (Join-Path $ToolsDir "adb.exe")) {
        $env:PATH = "$ToolsDir;$env:PATH"
        $UserPath = [Environment]::GetEnvironmentVariable("Path", "User")
        if ($UserPath -notlike "*$ToolsDir*") {
            [Environment]::SetEnvironmentVariable("Path", "$UserPath;$ToolsDir", "User")
        }
    }
}

if (-not $SkipFirewall) {
    Write-Host "=== 3/4 Allowing UDP 47800 for Wi-Fi mode (if elevated) ===" -ForegroundColor Cyan
    $IsAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
    if ($IsAdmin) {
        netsh advfirewall firewall delete rule name="Universal Phone Controller (UDP 47800)" | Out-Null
        netsh advfirewall firewall add rule name="Universal Phone Controller (UDP 47800)" dir=in action=allow protocol=UDP localport=47800 | Out-Null
    } else {
        Write-Host "Not running as Administrator; skipping Windows Firewall rule (USB ADB mode needs no firewall rule)."
    }
}

if (-not $SkipApk) {
    Write-Host "=== 4/4 Installing APK & Game Profiles (if phone connected via USB) ===" -ForegroundColor Cyan
    if (-not (Test-Path $ApkPath)) {
        New-Item -ItemType Directory -Force -Path (Split-Path -Parent $ApkPath) | Out-Null
        $rel = Invoke-RestMethod "https://api.github.com/repos/$Repo/releases/latest"
        $apkAsset = $rel.assets | Where-Object { $_.name -eq "app-release.apk" } | Select-Object -First 1
        if ($apkAsset) { Invoke-WebRequest -Uri $apkAsset.browser_download_url -OutFile $ApkPath }
    }
    $dev = (& adb get-state 2>$null)
    if ($LASTEXITCODE -eq 0 -and (Test-Path $ApkPath)) {
        & adb install -r $ApkPath
        & adb shell am start -n dev.touchport/dev.touchport.MainActivity
        Start-Sleep -Seconds 2
        if (Test-Path $ProfilesJson) {
            & adb shell mkdir -p /sdcard/Android/data/dev.touchport/files
            & adb push $ProfilesJson /sdcard/Android/data/dev.touchport/files/import.json
            & adb shell am force-stop dev.touchport
            Start-Sleep -Seconds 1
            & adb shell am start -n dev.touchport/dev.touchport.MainActivity
        }
    } else {
        Write-Host "Connect your phone via USB (USB Debugging ON) and run start.bat."
    }
}

Write-Host "`nWindows setup complete! Run .\start.bat to launch." -ForegroundColor Green
