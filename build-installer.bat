@echo off
rem ==========================================================================
rem  Builds the Windows setup file (one .exe) for the Exam Scheduling System.
rem
rem  Needs on the DEVELOPER computer only:
rem    - JDK 17 (jpackage and jlink are included)
rem    - WiX Toolset 3.x on PATH (https://wixtoolset.org) - required by jpackage for .exe
rem  The USER computer needs nothing: the installer bundles a Java 17 runtime,
rem  the application, the help document and the sample data (NFR4, NFR5).
rem
rem  Output: target\installer\ExamSchedulingSystem-1.0.0.exe
rem ==========================================================================
setlocal
cd /d "%~dp0"
set APP_VERSION=1.0.0

call build.bat || goto :error

echo == Preparing installer input
if exist target\package rmdir /s /q target\package
if exist target\runtime rmdir /s /q target\runtime
if exist target\installer rmdir /s /q target\installer
mkdir target\package\docs
copy /y target\exam-scheduler.jar target\package\ > nul
copy /y src\main\resources\help\help.html target\package\docs\Help.html > nul
copy /y docs\UserManual.html target\package\docs\UserManual.html > nul
xcopy /e /i /q /y sample-data target\package\sample-data > nul

echo == Creating a small Java 17 runtime (java.base + java.desktop)
jlink --add-modules java.base,java.desktop --strip-debug --no-header-files --no-man-pages ^
      --output target\runtime || goto :error

echo == Running jpackage
jpackage --type exe ^
  --name ExamSchedulingSystem ^
  --app-version %APP_VERSION% ^
  --vendor "SE302 Team 5" ^
  --description "Exam Scheduling System for the Student Affairs Office" ^
  --input target\package ^
  --main-jar exam-scheduler.jar ^
  --main-class examscheduler.Main ^
  --runtime-image target\runtime ^
  --dest target\installer ^
  --win-dir-chooser ^
  --win-menu --win-menu-group "Exam Scheduling System" ^
  --win-shortcut ^
  --win-upgrade-uuid 6b1f3c2e-5a0d-4d61-9a43-3f0b5e2c7a11 || goto :error

echo.
echo Installer created in target\installer
dir /b target\installer
exit /b 0

:error
echo INSTALLER BUILD FAILED
exit /b 1
