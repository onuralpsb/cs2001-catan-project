@echo off
setlocal
pushd "%~dp0"
set "checkmode=%~1"
set "runner="
if defined JAVA_HOME call :findjava "%JAVA_HOME%\bin\java.exe"
if not defined runner for /d %%D in ("%USERPROFILE%\.jdks\*") do if not defined runner call :findjava "%%~fD\bin\java.exe"
if not defined runner for /f "delims=" %%J in ('where java.exe 2^>nul') do if not defined runner call :findjava "%%J"
if not defined runner (
  echo Java 21 or newer and catan.jar are required.
  echo Install a JDK and set JAVA_HOME, or open this project in IntelliJ IDEA.
  if /i not "%checkmode%"=="--check" pause
  exit /b 1
)
if /i "%checkmode%"=="--check" (
  echo Java and the game are ready.
  exit /b 0
)
start "" "%runner%" -jar "%~dp0catan.jar"
exit /b %errorlevel%

:findjava
if not exist "%~1" exit /b
"%~1" --dry-run -jar "%~dp0catan.jar" >nul 2>&1
if errorlevel 1 exit /b
if exist "%~dp1javaw.exe" (set "runner=%~dp1javaw.exe") else (set "runner=%~1")
exit /b
