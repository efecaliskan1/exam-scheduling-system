# Clean-PC Installation Test (Milestone 3)

"It runs on my computer" is not accepted. Run this checklist on a Windows computer that has
**no JDK/JRE, no IDE and no development tools**, with the **network disconnected**.
Record the results and keep a few screenshots for the release notes.

## Test environment and installer identification

| Field | Value |
|---|---|
| Tester | Deniz Karaman |
| Date | 2026-12-17 |
| Windows version (Win+R → `winver`) | Windows 11 Enterprise Evaluation, 26H2, 64-bit, OS build 26300.9457 |
| Environment | Fresh Hyper-V virtual machine; 4 virtual CPUs, 8 GB allocated RAM |
| Java installed before the test? | No; tester reported that Java was not recognized before installation |
| IDE/development tools | None installed in the fresh guest environment |
| Network | Guest Ethernet disabled before the initial test; no reconnection reported during the tests |
| Source revision | `c1dc426cdb6c687e70e08adc16e030d8fd3f037b` (local build and release tag) |
| Installer A (local build) | `ExamSchedulingSystem-1.0.0.exe`, 25,230,336 bytes (24.06 MiB) |
| Installer B (official release) | `ExamSchedulingSystem-1.0.0.exe`, 25,226,240 bytes (24.06 MiB), GitHub release `v1.0.0` |

Installer A SHA-256 (measured on both the host and guest):

`F9E6F95F365D480DEC3D73EF27A80BAE476040FBE2BAEC228E535618FE7F9250`

Installer B expected SHA-256 (GitHub release asset metadata):

`056fc7f3a1721cb2f48584df5327f0504b9508ddb475d54e240cc75ebe1fa4ef`

For installer B, the tester confirmed the expected file size and SHA-256 prefix `056FC7F3` in the guest. The complete computed hash was not recorded in the test log.

The detailed checklist was executed using installer A. After the installer mismatch was identified, a separate smoke test was performed using installer B. Both builds are associated with the same source revision, but the installer binaries are different. Detailed results for A are not represented as a complete test of B.

## Steps — Installer A (local build)

| # | Step | Expected | Result |
|---|---|---|---|
| 1 | Disconnect Wi-Fi / Ethernet | No network | PASS — guest Ethernet disabled |
| 2 | Double-click the setup file, accept defaults | Installs without asking for Java or other software (NFR4, NFR5) | PASS — installation completed without extra software |
| 3 | Start from the Start menu shortcut | Main window opens (NFR3) | PASS — application launched |
| 4 | Press F1 before importing anything | Help opens inside the program (FR12, NFR6) | PASS — Help opened offline |
| 5 | Import `app\sample-data\sampleData_AllAttendanceLists.csv` | "20 courses, 239 students" (FR1) | PASS — expected counts displayed |
| 6 | Import `app\sample-data\sampleData_AllClassroomsAndTheirCapacities.csv` | "10 classrooms, 400 seats" (FR2) | PASS — expected counts displayed |
| 7 | Import a broken classroom file (e.g. a line `R9;0`) | Error list with line numbers; program keeps running; old data kept (FR15, FR16, NFR8) | PASS — line 1: capacity must be a positive integer; previous data retained |
| 8 | Add 10 days and 4 non-overlapping slots | Lists update (FR4, FR5) | PASS — 2026-12-30 to 2027-01-08; 09:00–10:30, 11:00–12:30, 13:00–14:30, 15:00–16:30 |
| 9 | Try to add a duplicate date and an overlapping slot | Rejected with the period message (FR17) | PASS — both rejected, as reported by tester |
| 10 | Generate Schedule; measure with a phone stopwatch from click to result | Valid schedule within **10 s** (NFR7) | PASS — 3.17 s recorded with the host Windows stopwatch, including manual timing/reaction; result visible before stopwatch stopped |
| 11 | Check all four view tabs | Data shown (FR7-FR10) | PASS — Student, Course, Classroom and Day views displayed schedule data |
| 12 | Export to the Desktop, open in Excel/Notepad | 21 lines, correct columns (FR11) | PASS — CSV header and sample rows inspected; PowerShell confirmed 21 lines (20 exams + header) |
| 13 | Reduce the period to 1 day and 1 slot, then generate | No valid schedule found; extension suggested; views and export disabled (FR28-FR30) | PARTIAL — No Valid Schedule dialog and Edit Exam Period action observed; exact extension text and disabled views/export were not separately confirmed |
| 13a | Import a classroom file containing only R1;1 and generate | Capacity shortage message; no partial schedule (FR29) | PARTIAL — tester confirmed the capacity-specific hint that adding days cannot add seats; absence of a partial schedule was not separately checked |
| 13b | Restart without importing files | Generate button disabled (FR18) | PASS — Generate Schedule disabled |
| 14 | Open `app\docs\UserManual.html` | Manual opens in the browser | PASS — local HTML manual opened |
| 15 | Uninstall from Settings > Apps | Removed cleanly | PASS WITH NOTE — no files remained in the installation directory; empty `app`, `runtime` and `runtime\lib` directories remained. Start menu removal was not separately recorded for installer A. |

## Official release smoke test — Installer B (v1.0.0)

Performed in the same guest after uninstalling installer A. This was a targeted smoke test, not a repeat of the full clean-PC checklist.

| Check | Result |
|---|---|
| Installer identity | Expected byte count and SHA-256 prefix confirmed |
| Installation and application launch | PASS |
| Import both bundled sample CSV files | PASS — expected counts confirmed |
| Configure 10 days and 4 slots; generate schedule | PASS — schedule generated successfully; no separate stopwatch measurement |
| Uninstall from Settings > Apps | PASS — no matching Start menu entry and no remaining installation files reported by PowerShell |

## Non-functional summary

The following results apply to the detailed test of installer A unless otherwise specified.

| NFR | Verified by step | Pass? |
|---|---|---|
| NFR1 first-time user ≤ 30 min with Help | ask a friend to do steps 3-12 using only Help | NOT TESTED — tester is a team member and the session was guided; independent first-time-user test remains outstanding |
| NFR2 everything through the GUI | all steps | PASS for exercised application workflows — PowerShell was used only for test fixtures and verification |
| NFR3 Windows 10/11 64-bit | 3 | PASS on Windows 11 x64; Windows 10 not independently clean-tested in this session |
| NFR4 single setup file | 2 | PASS — both installers |
| NFR5 no extra software | 2 | PASS — both installers |
| NFR6 offline | 1-14 | PASS for exercised workflows in the disconnected guest |
| NFR7 <= 10 s on the reference 8 GB RAM configuration | 10; record actual hardware and measured time | PASS on the 8 GB / 4 vCPU VM — 3.17 s; physical reference PC and official installer timing not separately tested |
| NFR8 keeps running after bad file | 7 | PASS |
| NFR9 English only | all screens | PASS for observed application screens; not an exhaustive localization audit |

## Evidence

Screenshots from the detailed local-build test are stored in [test-evidence/clean-pc-2026-12-17](test-evidence/clean-pc-2026-12-17/):

- [Windows version](test-evidence/clean-pc-2026-12-17/01-windows-version.webp)
- [Invalid classroom file rejection](test-evidence/clean-pc-2026-12-17/02-invalid-classroom.webp)
- [Imported data counts](test-evidence/clean-pc-2026-12-17/03-imported-data.webp)
- [Ten days and four slots](test-evidence/clean-pc-2026-12-17/04-exam-period.webp)
- [Student view](test-evidence/clean-pc-2026-12-17/05-student-view.webp), [Course view](test-evidence/clean-pc-2026-12-17/06-course-view.webp), [Classroom view](test-evidence/clean-pc-2026-12-17/07-classroom-view.webp), [Day view](test-evidence/clean-pc-2026-12-17/08-day-view.webp)

The original screen recording shows the stopwatch stopped at 3.17 s. It is not included in the repository because it also shows the host desktop. The official-release smoke test and the remaining checks are documented from tester confirmations and console outputs rather than additional screenshots.

## Conclusion

The local build completed the main installation, offline usage, scheduling, viewing, export and removal workflows on a fresh Windows 11 VM. The official release passed the targeted installation, import, generation and uninstall smoke test. Remaining verification items are the independent first-time-user test (NFR1), the unconfirmed portions of steps 13 and 13a, and a complete clean-PC regression test of the official release if required. Empty directories after uninstalling installer A were noted as a minor cleanup issue. No claim is made that every requirement was independently verified on both installers.
