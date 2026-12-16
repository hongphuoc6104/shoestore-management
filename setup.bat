@echo off
rem ============================================================================
rem Cai dat lan dau tren Windows:
rem   1. Phat hien JDK 21+ (hoac tu dong tai Portable Temurin JDK 21 vao .tools\jdk)
rem   2. Bien dich va dong goi Fat JAR bang Maven Wrapper (mvnw.cmd)
rem   3. Khoi tao CSDL SQLite shoestore.db va nap du lieu mau 90 ngay
rem Tuy chon: setup.bat [--with-tests] [--skip-clean] [--no-pause]
rem ============================================================================
setlocal EnableExtensions DisableDelayedExpansion
chcp 65001 >nul

set "PAUSE_ON_EXIT=0"
set "_CMD=%CMDCMDLINE:"=%"
if /i not "%_CMD: /c =%"=="%_CMD%" set "PAUSE_ON_EXIT=1"

set "RUN_TESTS=0"
set "SKIP_CLEAN=0"
set "NO_PAUSE=0"
:parse_args
if "%~1"=="" goto :args_done
if /i "%~1"=="--with-tests" set "RUN_TESTS=1"
if /i "%~1"=="test" set "RUN_TESTS=1"
if /i "%~1"=="--skip-clean" set "SKIP_CLEAN=1"
if /i "%~1"=="--no-pause" set "NO_PAUSE=1"
shift
goto :parse_args
:args_done
if "%NO_PAUSE%"=="1" set "PAUSE_ON_EXIT=0"

for %%I in ("%~dp0.") do set "PROJECT_DIR=%%~fI"
echo ======================================================================
echo   CAI DAT PHAN MEM QUAN LY CUA HANG GIAY DEP ^(WINDOWS^)
echo   Thu muc du an: "%PROJECT_DIR%"
echo ======================================================================

echo.
echo [1/3] Kiem tra moi truong Java JDK 21...
call "%PROJECT_DIR%\scripts\common.bat" jdk --quiet
if not errorlevel 1 goto :jdk_ready

echo [INFO] Chua tim thay JDK 21 tren may. He thong se tai Portable Eclipse Temurin JDK 21 vao .tools\jdk ...
set "ADOPTIUM_ARCH=x64"
if /i "%PROCESSOR_ARCHITECTURE%"=="ARM64" set "ADOPTIUM_ARCH=aarch64"
if /i "%PROCESSOR_ARCHITEW6432%"=="ARM64" set "ADOPTIUM_ARCH=aarch64"
set "SHOESTORE_TOOLS_DIR=%PROJECT_DIR%\.tools"
set "SHOESTORE_ARCH=%ADOPTIUM_ARCH%"
set "SHOESTORE_OS=windows"
set "SHOESTORE_PS1=%PROJECT_DIR%\scripts\install-jdk.ps1"
powershell -NoProfile -ExecutionPolicy Bypass -Command "& ([Scriptblock]::Create((Get-Content -LiteralPath $env:SHOESTORE_PS1 -Raw -Encoding UTF8)))"
if errorlevel 1 (
    echo [LOI] Khong the tai hoac giai nen Portable JDK 21. Vui long kiem tra ket noi Internet hoac tu cai JDK 21.
    goto :fail
)
call "%PROJECT_DIR%\scripts\common.bat" jdk
if errorlevel 1 (
    echo [LOI] Khong xac minh duoc Portable JDK 21 trong .tools\jdk.
    goto :fail
)

:jdk_ready
echo [OK] Su dung JDK %JAVA_MAJOR%: "%JAVA_HOME%"

echo.
echo [2/3] Bien dich va dong goi phan mem bang Maven Wrapper ^(lan dau can Internet^)...
pushd "%PROJECT_DIR%"
set "MAVEN_OPTS=-Dfile.encoding=UTF-8"
if "%RUN_TESTS%"=="1" (
    call "%PROJECT_DIR%\mvnw.cmd" -B clean package
) else if "%SKIP_CLEAN%"=="1" (
    call "%PROJECT_DIR%\mvnw.cmd" -B -q package -DskipTests
) else (
    call "%PROJECT_DIR%\mvnw.cmd" -B -q clean package -DskipTests
)
set "MVN_RC=%ERRORLEVEL%"
popd
if not "%MVN_RC%"=="0" (
    echo [LOI] Bien dich Maven that bai ^(ma loi %MVN_RC%^).
    goto :fail
)
if not exist "%JAR_PATH%" (
    echo [LOI] Khong tim thay tep dong goi "%JAR_PATH%" sau khi build.
    goto :fail
)
echo [OK] Da tao tep dong goi: "%JAR_PATH%"

echo.
echo [3/3] Khoi tao CSDL SQLite va du lieu mau...
pushd "%PROJECT_DIR%"
"%JAVA_BIN%" -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 -Dsun.stderr.encoding=UTF-8 -Djava.awt.headless=true -Dshoestore.home="%PROJECT_DIR%" -jar "%JAR_PATH%" --init-db
set "DB_RC=%ERRORLEVEL%"
popd
if not "%DB_RC%"=="0" (
    echo [LOI] Khoi tao CSDL shoestore.db that bai ^(ma loi %DB_RC%^).
    goto :fail
)
if not exist "%DB_PATH%" (
    echo [LOI] Khong tim thay tep CSDL "%DB_PATH%" sau khi khoi tao.
    goto :fail
)
echo [OK] CSDL SQLite da san sang: "%DB_PATH%"

echo.
echo ======================================================================
echo   [HOAN TAT] Cai dat thanh cong!
echo   Mo phan mem bang cach nhap dup: run.bat
echo   Tai khoan mac dinh: admin / 123456 ^| staff / 123456 ^| khachhang / 123456
echo ======================================================================
if "%PAUSE_ON_EXIT%"=="1" pause
endlocal & exit /b 0

:fail
echo.
if "%PAUSE_ON_EXIT%"=="1" pause
endlocal & exit /b 1
