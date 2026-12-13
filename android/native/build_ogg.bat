@echo off
rem Builds the Ogg Vorbis encoder the first-time setup uses (libz2eogg.so, arm64).
rem usage: build_ogg.bat NDK_FOLDER LIBOGG_FOLDER LIBVORBIS_FOLDER
rem Made with NDK 27.0.12077973, libogg 1.3.5 and libvorbis 1.3.7 from downloads.xiph.org.
setlocal
cd /d "%~dp0"
if "%~3"=="" (echo usage: build_ogg.bat NDK_FOLDER LIBOGG_FOLDER LIBVORBIS_FOLDER & exit /b 1)
set "CC=%~1\toolchains\llvm\prebuilt\windows-x86_64\bin\clang.exe"
set "O=%~2"
set "V=%~3\lib"
set "S="
for %%F in (analysis bitrate block codebook envelope floor0 floor1 info lookup lpc lsp mapping0 mdct psy registry res0 sharedbook smallft synthesis vorbisenc window) do call set S=%%S%% "%%V%%\%%F.c"
if not exist arm64-v8a mkdir arm64-v8a
"%CC%" --target=aarch64-linux-android21 -shared -fPIC -O3 -ffast-math -fvisibility=hidden -w -I. "-I%O%\include" "-I%~3\include" "-I%V%" z2eogg.c "%O%\src\bitwise.c" "%O%\src\framing.c" %S% -o arm64-v8a\libz2eogg.so -Wl,-soname,libz2eogg.so,-s,--gc-sections,-z,max-page-size=16384 -lm
exit /b %ERRORLEVEL%