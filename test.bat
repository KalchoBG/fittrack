@echo off
chcp 65001 >nul
setlocal
set "ROOT=%~dp0"
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot"
cd "%ROOT%"
"%ROOT%tools\apache-maven-3.9.9\bin\mvn.cmd" test
pause
