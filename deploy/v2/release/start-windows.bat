@echo off
rem =====================================================================
rem  FastJSON Lab - Windows launcher
rem
rem  Works out of the box: a trimmed JRE is bundled under jdk\jdk8 and
rem  jdk\jdk11, so no Java installation is required.
rem
rem  Version switching (fastjson / commons-io / mysql / JDK) is done from
rem  the web UI; this script only boots the lab and then supervises it so
rem  a switch can restart the JVM with a different JDK.
rem =====================================================================
setlocal enabledelayedexpansion
cd /d "%~dp0"

set "LAB_HOME=%~dp0"
if "%LAB_HOME:~-1%"=="\" set "LAB_HOME=%LAB_HOME:~0,-1%"

echo ============================================================
echo   FastJSON Lab
echo   Home: %LAB_HOME%
echo ============================================================
echo.

rem ---------- 1. locate java (bundled first) ----------
if not defined FASTJSON_JDK set "FASTJSON_JDK=jdk8"

set "JDK8_HOME=%LAB_HOME%\jdk\jdk8"
set "JDK11_HOME=%LAB_HOME%\jdk\jdk11"

set "JAVA_EXE="
if /i "%FASTJSON_JDK%"=="jdk11" (
  if exist "%JDK11_HOME%\bin\java.exe" set "JAVA_EXE=%JDK11_HOME%\bin\java.exe"
)
if /i "%FASTJSON_JDK%"=="jdk8" (
  if exist "%JDK8_HOME%\bin\java.exe" set "JAVA_EXE=%JDK8_HOME%\bin\java.exe"
)
rem fall back: any bundled JRE
if not defined JAVA_EXE if exist "%JDK8_HOME%\bin\java.exe"  set "JAVA_EXE=%JDK8_HOME%\bin\java.exe"
if not defined JAVA_EXE if exist "%JDK11_HOME%\bin\java.exe" set "JAVA_EXE=%JDK11_HOME%\bin\java.exe"
rem fall back: external java
if not defined JAVA_EXE if defined FASTJSON_JAVA_HOME (
  if exist "%FASTJSON_JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%FASTJSON_JAVA_HOME%\bin\java.exe"
)
if not defined JAVA_EXE if defined JAVA_HOME (
  if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
)
if not defined JAVA_EXE (
  for /f "delims=" %%J in ('where java.exe 2^>nul') do (
    if not defined JAVA_EXE set "JAVA_EXE=%%J"
  )
)

if not defined JAVA_EXE (
  echo [ERROR] java.exe not found and no bundled runtime present
  echo.
  echo   This package should contain jdk\jdk8\bin\java.exe.
  echo   If it is missing, the archive was not extracted completely.
  echo   Otherwise install JDK 8/11 or set FASTJSON_JAVA_HOME.
  echo.
  pause
  exit /b 1
)
echo [Java] %JAVA_EXE%

rem ---------- 2. verify required files ----------
if not exist "%LAB_HOME%\fastjson-rangefield-2.0.17-thin.jar" (
  echo [ERROR] missing fastjson-rangefield-2.0.17-thin.jar
  pause
  exit /b 1
)
if not exist "%LAB_HOME%\libs\fastjson-1.2.47.jar" (
  echo [ERROR] missing libs\ folder - extract the archive completely
  pause
  exit /b 1
)
if not exist "%LAB_HOME%\content\knowledge" (
  echo [ERROR] missing content\ folder - the knowledge base would be empty
  pause
  exit /b 1
)

rem ---------- 3. pick a free port ----------
if not defined FASTJSON_PORT set "FASTJSON_PORT=7080"
set "PORT="
set "NETSTAT_OUT=%TEMP%\fjlab-netstat-%RANDOM%.txt"
netstat -ano -p TCP > "%NETSTAT_OUT%" 2>nul
set /a PORT_MAX=%FASTJSON_PORT%+19
for /l %%P in (%FASTJSON_PORT%,1,!PORT_MAX!) do (
  if not defined PORT (
    findstr /c:":%%P " "%NETSTAT_OUT%" | findstr /c:"LISTENING" >nul 2>&1
    if errorlevel 1 set "PORT=%%P"
  )
)
if exist "%NETSTAT_OUT%" del "%NETSTAT_OUT%" >nul 2>&1
if not defined PORT (
  echo [ERROR] ports %FASTJSON_PORT%-!PORT_MAX! are all in use, free one first
  pause
  exit /b 1
)
echo [Port] %PORT%

rem ---------- 4. environment ----------
set "SERVER_ADDRESS=0.0.0.0"
set "SERVER_PORT=%PORT%"
set "LAB_MODE=range"
set "LAB_RANGE_VERSION=1.2.47"
set "LAB_BUILD_TIME=20261214"
set "FASTJSON_RUNTIME_ENABLED=true"
set "FASTJSON_RUNTIME_PROJECT_DIR=%LAB_HOME%"
set "LAB_STORAGE_ROOT=%LAB_HOME%\data"
set "FASTJSON_SUPERVISED=1"
set "JDK8_HOME=%JDK8_HOME%"
set "FASTJSON_JAVA8_HOME=%JDK8_HOME%"
set "FASTJSON_JAVA11_HOME=%JDK11_HOME%"
set "JDK11_HOME=%JDK11_HOME%"
set "DEFAULT_JDK=%FASTJSON_JDK%"

echo.
echo [Start] first boot takes 6-10 seconds...
echo [URL]   http://127.0.0.1:%PORT%/range
echo [Stop]  press Ctrl+C in this window
echo.

rem ---------- 5. supervise: restart JVM when the UI switches JDK ----------
set "SWITCH_DIR=%LAB_HOME%\poc-temp\runtime-switch"
if not exist "%SWITCH_DIR%" mkdir "%SWITCH_DIR%"
set "TARGET_FILE=%SWITCH_DIR%\target-version.txt"

:loop
rem CUR_SPEC ????????????????????????????
if exist "%TARGET_FILE%" (
  set "SPEC="
  for /f "usebackq delims=" %%L in ("%TARGET_FILE%") do set "SPEC=%%L"
  if defined SPEC set "CUR_SPEC=!SPEC!"
  del "%TARGET_FILE%" >nul 2>&1
)
if not defined CUR_SPEC set "CUR_SPEC=thin|fastjson-1.2.47.jar|commons-io-2.6.jar|mysql-connector-java-5.1.47.jar|jdk8"

set "FJ=1.2.47"
set "CIO=2.6"
set "MY=5.1.47"
set "JDKID=%FASTJSON_JDK%"
for /f "tokens=1,2,3,4,5 delims=|" %%a in ("!CUR_SPEC!") do (
  if /i "%%a"=="thin" (
    set "FJ=%%b"
    set "CIO=%%c"
    set "MY=%%d"
    if not "%%e"=="" set "JDKID=%%e"
  )
)
set "FJ=!FJ:fastjson-=!"
set "FJ=!FJ:.jar=!"
set "CIO=!CIO:commons-io-=!"
set "CIO=!CIO:.jar=!"
set "MY=!MY:mysql-connector-java-=!"
set "MY=!MY:.jar=!"

rem resolve java for the requested JDK
set "RUN_JAVA="
if /i "!JDKID!"=="jdk11" if exist "%JDK11_HOME%\bin\java.exe" set "RUN_JAVA=%JDK11_HOME%\bin\java.exe"
if /i "!JDKID!"=="jdk8"  if exist "%JDK8_HOME%\bin\java.exe"  set "RUN_JAVA=%JDK8_HOME%\bin\java.exe"
if not defined RUN_JAVA set "RUN_JAVA=%JAVA_EXE%"

set "CP=%LAB_HOME%\fastjson-rangefield-2.0.17-thin.jar"
set "CP=!CP!;%LAB_HOME%\libs\fastjson-!FJ!.jar"
set "CP=!CP!;%LAB_HOME%\libs\commons-io-!CIO!.jar"
set "CP=!CP!;%LAB_HOME%\libs\mysql-connector-java-!MY!.jar"

echo [Run] jdk=!JDKID! fastjson=!FJ! commons-io=!CIO! mysql=!MY!
"!RUN_JAVA!" -cp "!CP!" org.springframework.boot.loader.PropertiesLauncher

if exist "%TARGET_FILE%" (
  echo [Switch] target changed - restarting JVM...
  goto loop
)

echo.
echo [Stopped] exit code %ERRORLEVEL%
pause
