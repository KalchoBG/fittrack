@echo off
chcp 65001 >nul
set "ROOT=%~dp0"
"%ROOT%tools\mysql-8.0.42-winx64\bin\mysqladmin.exe" -h 127.0.0.1 -P 3306 -u root --protocol=TCP shutdown
echo MySQL е спрян.
pause
