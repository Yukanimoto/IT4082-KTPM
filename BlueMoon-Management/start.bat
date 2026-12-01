@echo off
cd /d "%~dp0"

where docker >nul 2>nul
if errorlevel 1 (
    echo Docker was not found. Install Docker Desktop, then run this file again.
    pause
    exit /b 1
)

docker info >nul 2>nul
if errorlevel 1 (
    echo Docker is not running. Start Docker Desktop, then run this file again.
    pause
    exit /b 1
)

docker compose up -d --build
if errorlevel 1 (
    echo Failed to start the application. Check the Docker output above.
    pause
    exit /b 1
)

echo.
echo BlueMoon Management is running at http://localhost:5174
echo Containers will keep running after this window or VS Code is closed.
echo To stop the application, run: docker compose down
