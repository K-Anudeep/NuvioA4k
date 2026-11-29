@echo off
setlocal EnableDelayedExpansion
set "ROOT=%~dp0"
set "ROOT=%ROOT:~0,-1%"
set "JAVA_HOME=%ROOT%\.toolchain\jdk"
set "GRADLE_USER_HOME=%ROOT%\.gradle-home"
set "PATH=%JAVA_HOME%\bin;%PATH%"

set "CLEAN_RUNTIME=0"
:parse_args
if "%~1"=="" goto args_done
if /i "%~1"=="--clean" set "CLEAN_RUNTIME=1"
shift
goto parse_args
:args_done

set "DESKTOP_VERSION="
if exist "%ROOT%\version.properties" (
    for /f "usebackq tokens=1,* delims==" %%A in ("%ROOT%\version.properties") do (
        if /i "%%A"=="desktop.versionName" set "DESKTOP_VERSION=%%B"
    )
)
if not defined DESKTOP_VERSION (
    echo ERROR: Missing desktop.versionName in "%ROOT%\version.properties"
    exit /b 1
)

echo [1/5] Building and syncing desktop runtime JARs...
call "%ROOT%\build.cmd"
if errorlevel 1 exit /b %errorlevel%

if not exist "%ROOT%\desktop-assets\icons\nuvio.ico" (
    echo ERROR: Missing icon at "%ROOT%\desktop-assets\icons\nuvio.ico"
    exit /b 1
)
if not exist "%ROOT%\desktop-assets\libmpv\libmpv-2.dll" (
    echo ERROR: Missing libmpv-2.dll at "%ROOT%\desktop-assets\libmpv\libmpv-2.dll"
    exit /b 1
)
if not exist "%ROOT%\desktop-assets\shaders\anime4k" (
    echo ERROR: Missing Anime4K shaders at "%ROOT%\desktop-assets\shaders\anime4k"
    exit /b 1
)

if "%CLEAN_RUNTIME%"=="1" (
    echo [2/5] Rebuilding slimmed JRE runtime image with jlink ^(--clean^)...
    if exist "%ROOT%\build\portable-runtime" rmdir /s /q "%ROOT%\build\portable-runtime"
)
if not exist "%ROOT%\build\portable-runtime\bin\java.exe" (
    echo [2/5] Creating slimmed JRE runtime image with jlink...
    if exist "%ROOT%\build\portable-runtime" rmdir /s /q "%ROOT%\build\portable-runtime"
    if not exist "%ROOT%\build" mkdir "%ROOT%\build"
    "%JAVA_HOME%\bin\jlink.exe" ^
        --add-modules java.base,java.desktop,java.logging,java.management,java.net.http,java.prefs,java.xml,jdk.crypto.ec,jdk.unsupported,jdk.zipfs,jdk.accessibility ^
        --strip-debug ^
        --no-man-pages ^
        --no-header-files ^
        --compress=zip-6 ^
        --output "%ROOT%\build\portable-runtime"
    if errorlevel 1 exit /b !errorlevel!
) else (
    echo [2/5] Reusing cached JRE runtime image at build\portable-runtime ^(pass --clean to rebuild^)...
)

echo [3/5] Packaging portable Windows GUI app-image with jpackage...
if exist "%ROOT%\release\Nuvio" rmdir /s /q "%ROOT%\release\Nuvio"
if exist "%ROOT%\release\NuvioA4k" rmdir /s /q "%ROOT%\release\NuvioA4k"
if exist "%ROOT%\release\Nuvio-Portable-Windows-x64.zip" del /f /q "%ROOT%\release\Nuvio-Portable-Windows-x64.zip"
if exist "%ROOT%\release\NuvioA4k-Windows-Portable-x64.zip" del /f /q "%ROOT%\release\NuvioA4k-Windows-Portable-x64.zip"
if not exist "%ROOT%\release" mkdir "%ROOT%\release"

"%JAVA_HOME%\bin\jpackage.exe" ^
    --type app-image ^
    --name NuvioA4k ^
    --app-version %DESKTOP_VERSION% ^
    --vendor "NuvioA4k - Windows" ^
    --description "NuvioA4k - Windows (NuvioMobile port with Anime4K v4.0.1 and WASAPI Passthrough)" ^
    --icon "%ROOT%\desktop-assets\icons\nuvio.ico" ^
    --input "%ROOT%\runtime-dist\lib" ^
    --main-jar composeApp-desktop.jar ^
    --main-class com.nuvio.app.MainKt ^
    --runtime-image "%ROOT%\build\portable-runtime" ^
    --dest "%ROOT%\release" ^
    --java-options "-Xms64m" ^
    --java-options "-Xmx512m" ^
    --java-options "-XX:+UseG1GC" ^
    --java-options "-XX:MaxGCPauseMillis=10" ^
    --java-options "-XX:G1PeriodicGCInterval=15000" ^
    --java-options "-XX:+G1PeriodicGCInvokesConcurrent" ^
    --java-options "-XX:MinHeapFreeRatio=15" ^
    --java-options "-XX:MaxHeapFreeRatio=35" ^
    --java-options "-XX:+UseStringDeduplication" ^
    --java-options "-XX:+AutoCreateSharedArchive" ^
    --java-options "-XX:SharedArchiveFile=$APPDIR/nuvio.jsa" ^
    --java-options "-Dskiko.vsync.enabled=true" ^
    --java-options "--add-opens=java.desktop/java.awt=ALL-UNNAMED" ^
    --java-options "--add-opens=java.desktop/sun.awt.windows=ALL-UNNAMED"
if errorlevel 1 exit /b %errorlevel%

echo [4/5] Copying desktop-assets (libmpv + Anime4K shaders + icon)...
mkdir "%ROOT%\release\NuvioA4k\desktop-assets\libmpv"
mkdir "%ROOT%\release\NuvioA4k\desktop-assets\shaders\anime4k"
mkdir "%ROOT%\release\NuvioA4k\desktop-assets\icons"
copy /y "%ROOT%\desktop-assets\libmpv\libmpv-2.dll" "%ROOT%\release\NuvioA4k\desktop-assets\libmpv\" >nul
xcopy /y /q "%ROOT%\desktop-assets\shaders\anime4k\*" "%ROOT%\release\NuvioA4k\desktop-assets\shaders\anime4k\" >nul
copy /y "%ROOT%\desktop-assets\icons\nuvio.ico" "%ROOT%\release\NuvioA4k\desktop-assets\icons\" >nul

echo [5/5] Creating release\NuvioA4k-Windows-Portable-x64.zip...
powershell -NoProfile -Command "Add-Type -AssemblyName System.IO.Compression.FileSystem; [System.IO.Compression.ZipFile]::CreateFromDirectory('%ROOT%\release\NuvioA4k', '%ROOT%\release\NuvioA4k-Windows-Portable-x64.zip', [System.IO.Compression.CompressionLevel]::Fastest, $true)"
if errorlevel 1 exit /b %errorlevel%

echo DONE! Portable release created at:
echo   - %ROOT%\release\NuvioA4k\NuvioA4k.exe
echo   - %ROOT%\release\NuvioA4k-Windows-Portable-x64.zip
