@echo off
setlocal
cd /d "%~dp0"
set "ADB=C:\AndroidSDK\platform-tools\adb.exe"
set "PKG=com.personal.zalia17"
set "BT="
for /d %%D in ("C:\AndroidSDK\build-tools\*") do set "BT=%%D"
set "PLAT="
for /d %%D in ("C:\AndroidSDK\platforms\*") do set "PLAT=%%D"
set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo Using build tools %BT% and platform %PLAT%
if not exist "%PLAT%\android.jar" (echo android.jar not found under C:\AndroidSDK\platforms & pause & exit /b 1)

echo Compiling the touch controls...
if exist touch_build rmdir /s /q touch_build
mkdir touch_build\stub touch_build\cls touch_build\dex
javac -nowarn --release 8 -cp "%PLAT%\android.jar" -d touch_build\stub touch\RunnerJNILib.java > touch_compile.txt 2>&1 || (type touch_compile.txt & echo stub compile failed & pause & exit /b 1)
javac -nowarn --release 8 -cp "%PLAT%\android.jar;touch_build\stub" -d touch_build\cls touch\ZTouch.java touch\ZShot.java touch\ZPanel.java touch\ZSaves.java touch\ZRumble.java touch\ZUpdate.java touch\ZSetup.java touch\ZData.java touch\ZBuild.java touch\ZAudio.java touch\ZOgg.java touch\ZPadSetup.java touch\ZSprite.java touch\ZMusic.java >> touch_compile.txt 2>&1 || (type touch_compile.txt & echo compile failed & pause & exit /b 1)
jar cf touch_build\cls.jar -C touch_build\cls . >> touch_compile.txt 2>&1 || (type touch_compile.txt & echo jar failed & pause & exit /b 1)
call "%BT%\d8.bat" --release --min-api 21 --lib "%PLAT%\android.jar" --classpath touch_build\stub --output touch_build\dex touch_build\cls.jar >> touch_compile.txt 2>&1 || (type touch_compile.txt & echo d8 failed & pause & exit /b 1)
copy /y touch_build\dex\classes.dex touch_build\classes2.dex >nul
copy /y touch_build\classes2.dex touch_classes2.dex >nul

echo Adding it to the APK...
copy /y zalia17touch_unsigned.apk touch_build\zt.apk >nul
pushd touch_build
jar uf0M zt.apk classes2.dex || (popd & echo jar failed & pause & exit /b 1)
popd
"%BT%\zipalign.exe" -f 4 touch_build\zt.apk zalia17touch_aligned.apk || (echo zipalign failed & pause & exit /b 1)
echo Signing - enter the keystore password when asked.
call "%BT%\apksigner.bat" sign --ks "C:\AndroidSDK\BLANK GAME.keystore" --ks-key-alias default_alias --min-sdk-version 21 --out zalia17touch.apk zalia17touch_aligned.apk || (echo signing failed & pause & exit /b 1)

echo Plug in the handheld (USB debugging on) and accept the prompt on its screen.
"%ADB%" wait-for-device
echo Installing (keeps your save)...
"%ADB%" install -r zalia17touch.apk > ht_install.txt 2>&1
type ht_install.txt
"%ADB%" logcat -c
"%ADB%" shell monkey -p %PKG% -c android.intent.category.LAUNCHER 1 >nul
echo.
echo Game launched. Play for 60 seconds.
timeout /t 60 /nobreak >nul
"%ADB%" shell screencap -p /sdcard/zalia_t1.png
"%ADB%" pull /sdcard/zalia_t1.png ht_screen.png >nul
"%ADB%" logcat -d -v time > ht_log.txt
"%ADB%" logcat -d -b crash -v time > ht_crash.txt
echo DONE - logs and screenshot saved.
pause
