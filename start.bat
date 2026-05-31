@echo off
cd /d "%~dp0"

echo ================================================
echo   鱼皮文献助手 - Literature Assistant
echo ================================================
echo.

echo [1/2] Starting Backend (Spring Boot)...
echo    Backend will run on http://localhost:8086
echo    API Docs: http://localhost:8086/api/doc.html
echo.
call mvnw.cmd spring-boot:run

pause