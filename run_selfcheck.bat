@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
if exist "..\.jdk\bin\javac.exe" set "JAVA_HOME=%~dp0..\.jdk"
set "JAVAC=javac"
set "JAVA=java"
if defined JAVA_HOME set "JAVAC=%JAVA_HOME%\bin\javac.exe"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java.exe"
if not exist build mkdir build
"%JAVAC%" -encoding UTF-8 -d build src\ru\edu\pr10\*.java
if errorlevel 1 exit /b 1
"%JAVA%" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp build ru.edu.pr10.SelfCheck %*
exit /b %errorlevel%
