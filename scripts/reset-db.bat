@echo off
rem Xoa CSDL shoestore.db (kem -wal, -shm, -journal). Lan chay ke tiep se nap lai du lieu mau.
rem Cu phap: scripts\reset-db.bat [-y]
setlocal EnableExtensions DisableDelayedExpansion
chcp 65001 >nul
for %%I in ("%~dp0..") do set "PROJECT_DIR=%%~fI"
set "DB_PATH=%PROJECT_DIR%\shoestore.db"
if /i not "%~1"=="-y" (
    set /p "ANSWER=Xoa toan bo du lieu trong shoestore.db? [y/N] "
)
if /i not "%~1"=="-y" if /i not "%ANSWER%"=="y" (
    echo Da huy.
    endlocal & exit /b 0
)
for %%F in ("%DB_PATH%" "%DB_PATH%-wal" "%DB_PATH%-shm" "%DB_PATH%-journal") do (
    if exist "%%~F" (
        del /f /q "%%~F"
        echo [OK] Da xoa %%~nxF
    )
)
echo [OK] Lan chay tiep theo ^(run.bat^) se tao CSDL moi voi du lieu mau.
endlocal & exit /b 0
