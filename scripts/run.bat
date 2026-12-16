@echo off
rem Uy quyen ve run.bat tai thu muc goc du an.
call "%~dp0..\run.bat" %*
exit /b %ERRORLEVEL%
