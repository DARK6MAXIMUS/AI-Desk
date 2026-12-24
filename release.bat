@echo off
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\release.ps1" %*
if errorlevel 1 (
    echo.
    echo Release failed. See message above.
)
pause
