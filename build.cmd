@echo off
setlocal
set "ROOT=%~dp0"
set "ROOT=%ROOT:~0,-1%"
set "JAVA_HOME=%ROOT%\.toolchain\jdk"
set "GRADLE_USER_HOME=%ROOT%\.gradle-home"
set "PATH=%JAVA_HOME%\bin;%PATH%"
call "%ROOT%\gradlew.bat" :composeApp:syncDesktopRuntime --no-daemon %*
