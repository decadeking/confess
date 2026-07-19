@echo off
echo ===== XiaoYi Backend Startup (JDK 21) =====
echo.

set JAVA_HOME=D:\Program Files\Java\jdk-21.0.11
set PATH=%JAVA_HOME%\bin;%PATH%

echo JAVA_HOME = %JAVA_HOME%
echo.
"%JAVA_HOME%\bin\java" -version 2>&1 | findstr "version"
echo.

echo [1/2] Starting Spring Boot (port 8080)...
echo        Hot reload: devtools enabled - change Java files to auto-restart
start "XiaoYi-SpringBoot" cmd /k "cd /d %~dp0spring-boot-server && set JAVA_HOME=D:\Program Files\Java\jdk-21.0.11 && set PATH=%JAVA_HOME%\bin;%%PATH%% && mvn spring-boot:run"

timeout /t 5 >nul

echo [2/2] Starting FastAPI (port 8000)...
echo        Hot reload: --reload enabled - change Python files to auto-restart
start "XiaoYi-FastAPI" cmd /k "cd /d %~dp0fastapi-server && pip install -r requirements.txt -q 2>nul && uvicorn app.main:app --reload --host 0.0.0.0 --port 8000"

echo.
echo ===== All services starting =====
echo   Frontend:   http://localhost:5173
echo   Spring Boot: http://localhost:8080  (health: /api/health)
echo   FastAPI:    http://localhost:8000  (docs: /docs)
echo.
echo Close the popup windows to stop the services.
echo.
pause