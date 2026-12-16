@echo off
rem Chay toan bo bo kiem thu JUnit 5 (tu dong tai Portable JDK 21 neu may chua co JDK 21).
setlocal EnableExtensions DisableDelayedExpansion
chcp 65001 >nul
for %%I in ("%~dp0..") do set "PROJECT_DIR=%%~fI"
call "%PROJECT_DIR%\scripts\common.bat" jdk --quiet
if errorlevel 1 (
    call "%PROJECT_DIR%\setup.bat" --no-pause --skip-clean || (endlocal & exit /b 1)
    call "%PROJECT_DIR%\scripts\common.bat" jdk || (endlocal & exit /b 1)
)
cd /d "%PROJECT_DIR%"
set "MAVEN_OPTS=-Dfile.encoding=UTF-8"
call "%PROJECT_DIR%\mvnw.cmd" -B test %*
set "STATUS=%ERRORLEVEL%"
echo.
echo [INFO] Bao cao chi tiet: target\surefire-reports\
endlocal & exit /b %STATUS%
