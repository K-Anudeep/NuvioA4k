@echo off
setlocal
set "ROOT=%~dp0"
set "ROOT=%ROOT:~0,-1%"
set "JAVA_HOME=%ROOT%\.toolchain\jdk"
set "PATH=%JAVA_HOME%\bin;%PATH%"

set "NEED_BUILD=0"
if /i "%~1"=="--rebuild" (
    set "NEED_BUILD=1"
    shift
)
if not exist "%ROOT%\runtime-dist\lib\composeApp-desktop*.jar" (
    set "NEED_BUILD=1"
)

if "%NEED_BUILD%"=="1" (
    call "%ROOT%\build.cmd"
    if errorlevel 1 exit /b %errorlevel%
)

start "" "%JAVA_HOME%\bin\javaw.exe" ^
    "-Dnuvio.desktop.root=%ROOT%" ^
    -Xms64m ^
    -Xmx512m ^
    -XX:+UseG1GC ^
    -XX:MaxGCPauseMillis=10 ^
    -XX:G1PeriodicGCInterval=15000 ^
    -XX:MinHeapFreeRatio=15 ^
    -XX:MaxHeapFreeRatio=35 ^
    -XX:+UseStringDeduplication ^
    -Dskiko.vsync.enabled=true ^
    --add-opens=java.desktop/java.awt=ALL-UNNAMED ^
    --add-opens=java.desktop/sun.awt.windows=ALL-UNNAMED ^
    -cp "%ROOT%\runtime-dist\lib\*" ^
    com.nuvio.app.MainKt %*
