@echo off
setlocal
cd /d "%~dp0"
set "ADB=C:\AndroidSDK\platform-tools\adb.exe"
if not exist zalia17touch.apk (echo zalia17touch.apk not found. Run test_touch.bat first. & pause & exit /b 1)
for /f %%A in ('dir /b /o:d zalia17touch.apk zalia17touch_unsigned.apk') do set "NEWEST=%%A"
if /i "%NEWEST%"=="zalia17touch_unsigned.apk" (echo. & echo WARNING: a newer build is waiting that has not been signed yet. & echo Run test_touch.bat instead to sign and install the new build. & echo Press a key to install the OLDER signed build anyway, or close this window. & pause)
echo Plug in ONE device (USB debugging on) and accept the prompt on its screen.
"%ADB%" wait-for-device
echo Installing the last signed build (keeps any save on the device)...
"%ADB%" install -r zalia17touch.apk
"%ADB%" shell monkey -p com.personal.zalia17 -c android.intent.category.LAUNCHER 1 >nul
echo Done. The game should be starting.
pause
