@echo off
rem Uy quyen ve setup.bat tai thu muc goc du an.
call "%~dp0..\setup.bat" %*
exit /b %ERRORLEVEL%
