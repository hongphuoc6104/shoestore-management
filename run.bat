@echo off
rem ============================================================================
rem Khoi chay Phan mem Quan ly Cua hang Giay Dep tren Windows.
rem   - Uu tien su dung Portable JDK 21 trong .tools\jdk (neu co), hoac Java 21 he thong.
rem   - Tu dong chay setup.bat neu chua co target\shoestore-app.jar hoac chua co Java 21.
rem   - Hoat dong khi nhap dup tu Windows Explorer hoac goi tu bat ky thu muc nao.
rem ============================================================================
setlocal EnableExtensions DisableDelayedExpansion
chcp 65001 >nul

set "PAUSE_ON_EXIT=0"
set "_CMD=%CMDCMDLINE:"=%"
if /i not "%_CMD: /c =%"=="%_CMD%" set "PAUSE_ON_EXIT=1"

for %%I in ("%~dp0.") do set "PROJECT_DIR=%%~fI"

if not exist "%PROJECT_DIR%\target\shoestore-app.jar" (
    echo [INFO] Chua co tep target\shoestore-app.jar. Dang chay setup.bat lan dau...
    call "%PROJECT_DIR%\setup.bat" --no-pause --skip-clean
    if errorlevel 1 goto :fail
)

call "%PROJECT_DIR%\scripts\common.bat" jre --quiet
if errorlevel 1 (
    echo [INFO] Chua co Java 21 tren may. Dang chay setup.bat de tai Portable JDK 21...
    call "%PROJECT_DIR%\setup.bat" --no-pause --skip-clean
    if errorlevel 1 goto :fail
    call "%PROJECT_DIR%\scripts\common.bat" jre
    if errorlevel 1 goto :fail
)

cd /d "%PROJECT_DIR%"
echo [INFO] Dang khoi dong Phan mem Quan ly Cua hang Giay Dep ^(Java %JAVA_MAJOR%^)...
"%JAVA_BIN%" -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -Dshoestore.home="%PROJECT_DIR%" -jar "%JAR_PATH%" %*
set "APP_RC=%ERRORLEVEL%"
if not "%APP_RC%"=="0" (
    echo [LOI] Phan mem ket thuc voi ma loi %APP_RC%.
    goto :fail_code
)
endlocal & exit /b 0

:fail
set "APP_RC=1"
:fail_code
if "%PAUSE_ON_EXIT%"=="1" pause
endlocal & exit /b %APP_RC%
