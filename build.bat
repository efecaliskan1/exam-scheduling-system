@echo off
rem Compiles, runs all tests and builds target\exam-scheduler.jar (JDK 17 needed, no other tools).
rem Works on a partial repository too: steps with nothing to do are skipped.
rem Usage: build.bat          (build + test)
rem        build.bat run      (build + start the application)
setlocal enabledelayedexpansion
cd /d "%~dp0"

if exist target rmdir /s /q target
mkdir target\classes
mkdir target\test-classes

rem Source lists use quoted paths with forward slashes, so folders with spaces work.
set COUNT=0
type nul > target\main-sources.txt
if exist src\main\java (
  for /r "src\main\java" %%f in (*.java) do (
    set "p=%%~ff"
    echo "!p:\=/!">> target\main-sources.txt
    set /a COUNT+=1
  )
)
if !COUNT! == 0 (
  echo No Java sources yet - nothing to build.
  exit /b 0
)

echo == Compiling application
javac --release 17 -encoding UTF-8 -d target\classes @target\main-sources.txt || goto :error
if exist src\main\resources xcopy /e /i /q /y src\main\resources target\classes > nul

if exist src\test\java\examscheduler\AllTests.java (
  echo == Compiling and running tests
  type nul > target\test-sources.txt
  for /r "src\test\java" %%f in (*.java) do (
    set "p=%%~ff"
    echo "!p:\=/!">> target\test-sources.txt
  )
  javac --release 17 -encoding UTF-8 -cp target\classes -d target\test-classes @target\test-sources.txt || goto :error
  java -cp target\classes;target\test-classes examscheduler.AllTests || goto :error
) else (
  echo == No tests yet - skipped
)

if exist src\main\java\examscheduler\Main.java (
  echo == Packaging
  jar --create --file target\exam-scheduler.jar --main-class examscheduler.Main -C target\classes . || goto :error
  echo Built target\exam-scheduler.jar
  if /i "%1"=="run" java -jar target\exam-scheduler.jar
) else (
  echo == Main.java not written yet - compiled and tested only, no JAR
)

echo %cmdcmdline% | find /i "%~0" >nul && pause
exit /b 0

:error
echo BUILD FAILED
echo %cmdcmdline% | find /i "%~0" >nul && pause
exit /b 1
