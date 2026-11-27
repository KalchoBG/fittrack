@echo off
chcp 65001 >nul
setlocal
set "ROOT=%~dp0"
set "MYSQL_BIN=%ROOT%tools\mysql-8.0.42-winx64\bin"
set "DATA=%ROOT%tools\mysql-data"
set "MVN=%ROOT%tools\apache-maven-3.9.9\bin\mvn.cmd"
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot"

:: Стартирай MySQL, ако не работи на порт 3306
powershell -NoProfile -Command "(Test-NetConnection -ComputerName 127.0.0.1 -Port 3306 -WarningAction SilentlyContinue).TcpTestSucceeded" | findstr /C:"True" >nul
if errorlevel 1 (
    echo [FitTrack] Стартиране на MySQL...
    start "FitTrack MySQL" /min ""%MYSQL_BIN%\mysqld.exe" --datadir="%DATA%" --port=3306 --bind-address=127.0.0.1 --mysqlx=OFF --log-error="%ROOT%tools\mysql-server.log"
    timeout /t 10 /nobreak >nul
)

echo [FitTrack] Стартиране на приложението...
cd "%ROOT%"
"%MVN%" -q javafx:run
