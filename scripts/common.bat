@echo off
rem Ham dung chung: xac dinh PROJECT_DIR, JAR_PATH, DB_PATH va tim Java 21+ (uu tien .tools\jdk).
rem Cu phap: call "%~dp0common.bat" [jdk|jre] [--quiet]
set "REQ_MODE=%~1"
if /i not "%REQ_MODE%"=="jre" set "REQ_MODE=jdk"
set "QUIET_MODE=%~2"

for %%I in ("%~dp0..") do set "PROJECT_DIR=%%~fI"
set "JAR_PATH=%PROJECT_DIR%\target\shoestore-app.jar"
set "DB_PATH=%PROJECT_DIR%\shoestore.db"
set "TOOLS_DIR=%PROJECT_DIR%\.tools"
set "PORTABLE_JDK=%TOOLS_DIR%\jdk"
set "FOUND_JAVA_HOME="
set "JAVA_BIN="
set "JAVA_MAJOR=0"

rem 1. Uu tien Portable JDK 21 tai .tools\jdk (hoac .tools\jdk-21*)
call :try_home "%PORTABLE_JDK%" && goto :found
if exist "%TOOLS_DIR%" (
    for /d %%D in ("%TOOLS_DIR%\jdk*") do (
        call :try_home "%%~fD" && goto :found
    )
)

rem 2. Bien moi truong JAVA_HOME hien tai (bo qua an toan neu la Java 8/11/17 hoac chi co JRE)
if defined JAVA_HOME (
    set "SYS_JH=%JAVA_HOME:"=%"
    call :try_home_var SYS_JH && goto :found
)

rem 3. Tim javac.exe / java.exe tren PATH va suy ra thu muc goc JDK/JRE
for /f "usebackq delims=" %%P in (`where javac.exe 2^>nul`) do (
    for %%B in ("%%~dpP..") do call :try_home "%%~fB" && goto :found
)
if /i "%REQ_MODE%"=="jre" (
    for /f "usebackq delims=" %%P in (`where java.exe 2^>nul`) do (
        for %%B in ("%%~dpP..") do call :try_home "%%~fB" && goto :found
    )
)

rem 4. Cac thu muc cai dat JDK/JRE 21 pho bien tren Windows
call :scan_dir "%ProgramFiles%\Eclipse Adoptium" "jdk-21*" && goto :found
call :scan_dir "%ProgramFiles%\Java" "jdk-21*" && goto :found
call :scan_dir "%ProgramFiles%\Microsoft" "jdk-21*" && goto :found
call :scan_dir "%ProgramFiles%\Amazon Corretto" "jdk21*" && goto :found
call :scan_dir "%ProgramFiles%\BellSoft" "LibericaJDK-21*" && goto :found
if defined LOCALAPPDATA call :scan_dir "%LOCALAPPDATA%\Programs\Eclipse Adoptium" "jdk-21*" && goto :found
if /i "%REQ_MODE%"=="jre" (
    call :scan_dir "%ProgramFiles%\Eclipse Adoptium" "jre-21*" && goto :found
    if defined LOCALAPPDATA call :scan_dir "%LOCALAPPDATA%\Programs\Eclipse Adoptium" "jre-21*" && goto :found
)

if /i not "%QUIET_MODE%"=="--quiet" (
    echo [THONG BAO] Chua tim thay Java %REQ_MODE% 21 tro len tren he thong.
)
exit /b 1

:found
set "JAVA_HOME=%FOUND_JAVA_HOME%"
set "JAVA_BIN=%JAVA_HOME%\bin\java.exe"
set "PATH=%JAVA_HOME%\bin;%PATH%"
exit /b 0

:try_home_var
call set "TV_VAL=%%%~1%%"
call :try_home "%TV_VAL%"
exit /b %ERRORLEVEL%

:scan_dir
if not exist "%~1" exit /b 1
for /d %%D in ("%~1\%~2") do (
    call :try_home "%%~fD" && exit /b 0
)
exit /b 1

:try_home
set "CAND=%~1"
if "%CAND%"=="" exit /b 1
if "%CAND:~-1%"=="\" set "CAND=%CAND:~0,-1%"
if not exist "%CAND%\bin\java.exe" exit /b 1
if /i "%REQ_MODE%"=="jdk" if not exist "%CAND%\bin\javac.exe" exit /b 1
set "RAW_VER="
for /f "usebackq tokens=1,2,3" %%I in (`call "%CAND%\bin\java.exe" -version 2^>^&1`) do (
    if /i "%%J"=="version" if not defined RAW_VER set "RAW_VER=%%~K"
)
if not defined RAW_VER exit /b 1
set "CAND_MAJOR=0"
for /f "tokens=1,2 delims=.-+_" %%A in ("%RAW_VER%") do (
    if "%%A"=="1" (set "CAND_MAJOR=%%B") else (set "CAND_MAJOR=%%A")
)
set /a "CAND_NUM=0"
set /a "CAND_NUM=%CAND_MAJOR%+0" 2>nul
if %CAND_NUM% LSS 21 exit /b 1
set "FOUND_JAVA_HOME=%CAND%"
set "JAVA_MAJOR=%CAND_NUM%"
exit /b 0
