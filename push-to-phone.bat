@echo off
setlocal
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\push-to-phone.ps1" %*
set EXIT_CODE=%ERRORLEVEL%
echo.
if %EXIT_CODE% NEQ 0 (
    echo Push failed with exit code %EXIT_CODE%.
)
pause
exit /b %EXIT_CODE%
