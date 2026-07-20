@echo off
chcp 65001 >nul
title XiaoYi Launcher
echo ============================================
echo            XiaoYi Launcher
echo ============================================
echo.
echo  [1] Start ALL  (DB + Backend + Frontend)
echo  [2] Database only    (mysql / postgres / redis)
echo  [3] Backend only     (SpringBoot 8080 + FastAPI 8000)
echo  [4] Frontend only    (Vite 5173)
echo  [5] Backend + Frontend (skip DB)
echo  [6] Exit
echo.
set /p choice=Select [1-6]:

if "%choice%"=="1" goto start_all
if "%choice%"=="2" goto start_db
if "%choice%"=="3" goto start_backend
if "%choice%"=="4" goto start_frontend
if "%choice%"=="5" goto start_backend_frontend
if "%choice%"=="6" exit /b 0
echo Invalid choice.
pause
goto :eof

REM ============ Common: Java env ============
REM 沿用系统已有的 JAVA_HOME；若系统未配置，则提示用户先配置
:set_java
if not defined JAVA_HOME (
    echo        [WARN] System JAVA_HOME is not set. Using "java" from PATH.
    echo        If startup fails, please set JAVA_HOME in system environment.
) else (
    echo        Using system JAVA_HOME = %JAVA_HOME%
    set PATH=%JAVA_HOME%\bin;%PATH%
)
goto :eof

REM ============ Common: Docker check + start ============
:docker_start
echo [Docker] Checking daemon...
docker info >nul 2>&1
if errorlevel 1 (
    echo        [WARN] Docker daemon is NOT running. Skipping DB startup.
    echo        Please start Docker Desktop first if you need databases.
    exit /b 1
)
echo        Docker daemon detected. Starting containers in a new window...
start "XiaoYi-Docker-DB" cmd /k "cd /d %~dp0 && docker compose up -d mysql postgres redis && echo. && echo ===== Docker Containers Status ===== && docker compose ps && echo. && pause"
timeout /t 6 >nul
exit /b 0

REM ============ [1] ALL ============
:start_all
call :set_java
call :docker_start
echo.
echo [1/3] Spring Boot (port 8080) starting...
start "XiaoYi-SpringBoot" cmd /k "cd /d %~dp0spring-boot-server && mvn spring-boot:run"
timeout /t 5 >nul
echo [2/3] FastAPI (port 8000) starting...
start "XiaoYi-FastAPI" cmd /k "cd /d %~dp0fastapi-server && pip install -r requirements.txt -q 2>nul && uvicorn app.main:app --reload --host 0.0.0.0 --port 8000"
echo [3/3] Frontend (port 5173) starting...
start "XiaoYi-Frontend" cmd /k "cd /d %~dp0frontend && npx vite --host"
goto summary_all

REM ============ [2] DB only ============
:start_db
call :docker_start
echo.
echo ===== Container Access Info =====
echo   MySQL:      mysql -h127.0.0.1 -P3306 -uroot -pxiaoyi_mysql_2024  (db: xiaoyi_offline)
echo   PostgreSQL: PGPASSWORD=xiaoyi_pg_2024 psql -h127.0.0.1 -p5432 -Uxiaoyi -d xiaoyi
echo   Redis:      redis-cli -h 127.0.0.1 -p 6379 -a xiaoyi_redis_2024
echo.
pause
goto :eof

REM ============ [3] Backend only ============
:start_backend
call :set_java
echo.
echo [1/2] Spring Boot (port 8080) starting...
start "XiaoYi-SpringBoot" cmd /k "cd /d %~dp0spring-boot-server && mvn spring-boot:run"
timeout /t 5 >nul
echo [2/2] FastAPI (port 8000) starting...
start "XiaoYi-FastAPI" cmd /k "cd /d %~dp0fastapi-server && pip install -r requirements.txt -q 2>nul && uvicorn app.main:app --reload --host 0.0.0.0 --port 8000"
goto summary_backend

REM ============ [4] Frontend only ============
:start_frontend
echo.
echo Frontend (port 5173) starting...
start "XiaoYi-Frontend" cmd /k "cd /d %~dp0frontend && npx vite --host"
echo.
echo   Frontend: http://localhost:5173
echo.
pause
goto :eof

REM ============ [5] Backend + Frontend ============
:start_backend_frontend
call :set_java
echo.
echo [1/3] Spring Boot (port 8080) starting...
start "XiaoYi-SpringBoot" cmd /k "cd /d %~dp0spring-boot-server && mvn spring-boot:run"
timeout /t 5 >nul
echo [2/3] FastAPI (port 8000) starting...
start "XiaoYi-FastAPI" cmd /k "cd /d %~dp0fastapi-server && pip install -r requirements.txt -q 2>nul && uvicorn app.main:app --reload --host 0.0.0.0 --port 8000"
echo [3/3] Frontend (port 5173) starting...
start "XiaoYi-Frontend" cmd /k "cd /d %~dp0frontend && npx vite --host"
goto summary_all

:summary_backend
echo.
echo ===== Backend Services Starting =====
echo   Spring Boot: http://localhost:8080  (health: /api/health)
echo   FastAPI:     http://localhost:8000  (docs: /docs)
echo.
echo Close the popup windows to stop the services.
pause
goto :eof

:summary_all
echo.
echo ===== All Services Starting =====
echo   Docker DB:   mysql (3306) / postgres (5432) / redis (6379)
echo   Spring Boot: http://localhost:8080  (health: /api/health)
echo   FastAPI:     http://localhost:8000  (docs: /docs)
echo   Frontend:    http://localhost:5173
echo.
echo Close the popup windows to stop the services.
pause
goto :eof
