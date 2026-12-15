# Installation

## Requirements

- Windows 10 or Windows 11, 64-bit
- About 150 MB of free disk space
- Nothing else: Java is bundled, no Internet connection or database is used

## Steps

1. Download `ExamSchedulingSystem-1.0.0.exe` from the [Releases](../releases) page.
2. Double-click the file. If Windows SmartScreen shows "Windows protected your PC", click
   **More info** and then **Run anyway** (the installer is not code-signed).
3. Choose the installation folder (the default is fine) and click **Install**.
4. Start the program from **Start menu > Exam Scheduling System** or the desktop shortcut.

The installation folder contains:

| Item | Purpose |
|---|---|
| `ExamSchedulingSystem.exe` | the application |
| `runtime\` | bundled Java 17 runtime |
| `app\docs\Help.html` | the help document (also opened inside the program with F1) |
| `app\docs\UserManual.html` | the user manual |
| `app\sample-data\` | sample course and classroom files to try the program |

## Uninstall

Use **Settings > Apps > Installed apps > ExamSchedulingSystem > Uninstall**.
The program stores no data outside its folder; exported CSV files stay where you saved them.

## Building the installer (developers)

Needs JDK 17 and WiX Toolset 3.x on the developer computer only:

```bat
build-installer.bat
```

The setup file is written to `target\installer\`.
