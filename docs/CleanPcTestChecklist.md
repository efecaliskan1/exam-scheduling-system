# Clean-PC Installation Test (Milestone 3)

"It runs on my computer" is not accepted. Run this checklist on a Windows computer that has
**no JDK/JRE, no IDE and no development tools**, with the **network disconnected**.
Record the results and keep a few screenshots for the release notes.

| Field | Value |
|---|---|
| Tester | |
| Date | |
| Windows version (Win+R → `winver`) | Windows 10 / 11, 64-bit, build ____ |
| RAM | ____ GB |
| Java installed before the test? (`java -version` in cmd) | must say "not recognized" |
| Installer file and size | ExamSchedulingSystem-1.0.0.exe, ____ MB |

## Steps

| # | Step | Expected | Result |
|---|---|---|---|
| 1 | Disconnect Wi-Fi / Ethernet | No network | |
| 2 | Double-click the setup file, accept defaults | Installs without asking for Java or other software (NFR4, NFR5) | |
| 3 | Start from the Start menu shortcut | Main window opens (NFR3) | |
| 4 | Press F1 before importing anything | Help opens inside the program (FR12, NFR6) | |
| 5 | Import `app\sample-data\sampleData_AllAttendanceLists.csv` | "20 courses, 239 students" (FR1) | |
| 6 | Import `app\sample-data\sampleData_AllClassroomsAndTheirCapacities.csv` | "10 classrooms, 400 seats" (FR2) | |
| 7 | Import a broken classroom file (e.g. a line `R9;0`) | Error list with line numbers; program keeps running; old data kept (FR15, FR16, NFR8) | |
| 8 | Add 10 days and 4 non-overlapping slots | Lists update (FR4, FR5) | |
| 9 | Try to add a duplicate date and an overlapping slot | Rejected with the period message (FR17) | |
| 10 | Generate Schedule; measure with a phone stopwatch from click to result | Valid schedule within **10 s** (NFR7). Time: ____ s | |
| 11 | Check all four view tabs | Data shown (FR7-FR10) | |
| 12 | Export to the Desktop, open in Excel/Notepad | 21 lines, correct columns (FR11) | |
| 13 | Reduce the period to 1 day and 1 slot, then generate | No valid schedule found; extension suggested; views and export disabled (FR28-FR30) | |
| 13a | Import a classroom file containing only R1;1 and generate | Capacity shortage message; no partial schedule (FR29) | |
| 13b | Restart without importing files | Generate button disabled (FR18) | |
| 14 | Open `app\docs\UserManual.html` | Manual opens in the browser | |
| 15 | Uninstall from Settings > Apps | Removed cleanly | |

## Non-functional summary

| NFR | Verified by step | Pass? |
|---|---|---|
| NFR1 first-time user ≤ 30 min with Help | ask a friend to do steps 3-12 using only Help | |
| NFR2 everything through the GUI | all steps | |
| NFR3 Windows 10/11 64-bit | 3 | |
| NFR4 single setup file | 2 | |
| NFR5 no extra software | 2 | |
| NFR6 offline | 1-14 | |
| NFR7 <= 10 s on the reference 8 GB RAM configuration | 10; record actual hardware and measured time | |
| NFR8 keeps running after bad file | 7 | |
| NFR9 English only | all screens | |
