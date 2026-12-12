@echo off
setlocal
set "DIR=%~dp0"
set "EXE=%DIR%receiver\touchport-receiver.exe"

if not exist "%EXE%" (
    echo Downloading touchport-receiver.exe or building locally...
    powershell -NoProfile -ExecutionPolicy Bypass -File "%DIR%setup.ps1" -SkipApk
)

where adb >nul 2>nul
if %errorlevel%==0 (
    adb get-state >nul 2>nul
    if %errorlevel%==0 (
        echo Phone found over USB via ADB. Launching TouchPort on phone...
        adb reverse tcp:47800 tcp:47800 >nul 2>nul
        start "" /b cmd /c "timeout /t 1 /nobreak >nul & adb shell am start -n dev.touchport/dev.touchport.MainActivity >nul 2>nul"
    ) else (
        echo No phone on USB yet. Plug in any time ^(USB Debugging on^), or use Wi-Fi.
    )
) else (
    echo adb not in PATH. Run setup.ps1 first or use Wi-Fi mode.
)

echo Press Ctrl+C to stop.
"%EXE%" %*
if errorlevel 1 pause
