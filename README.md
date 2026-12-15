# Exam Scheduling System

A standalone Windows desktop application that creates examination timetables for the
**Student Affairs Office**. It imports course enrollments and classroom capacities, takes a
user-defined examination period, generates a valid schedule and shows it from four
perspectives (student, course, classroom, day). The result can be exported to a CSV file.

SE302 Software Engineering - Section 2 - Team 5 (2026-2027 Fall)

## Download and install

1. Open the **[Releases](../../releases)** page and download `ExamSchedulingSystem-1.0.0.exe`.
2. Double-click it and follow the setup wizard.
3. Start **Exam Scheduling System** from the Start menu or the desktop shortcut.

No Java, database or Internet connection is needed: the installer contains its own Java 17
runtime, the help document, the user manual and sample data. Supported: Windows 10 and 11, 64-bit.

Full instructions are in the **[Wiki](../../wiki)**.

## Features

- Import a course file (course codes + registered students) and a classroom file (name;capacity)
  with line-numbered error reports; rejected files never replace accepted data.
- Any set of exam dates (gaps and holidays allowed) and shared daily time slots.
- Automatic scheduling that never breaks the rules:
  - no student has two exams at the same time,
  - no student has exams in consecutive slots of the same day,
  - at most two exams per student per day,
  - every student gets exactly one seat, rooms are never over capacity,
  - one exam per classroom per slot; large courses are split across rooms.
- Balances the number of exams across days when possible.
- Student, course, classroom and day views; CSV export; built-in offline Help (F1).

## Build from source

Requirements: JDK 17 (nothing else).

```bat
build.bat            :: compile, run all tests, create target\exam-scheduler.jar
build.bat run        :: same, then start the application
build-installer.bat  :: create the Windows setup .exe (also needs WiX Toolset 3.x on PATH)
```

On Linux/macOS use `./build.sh` (the installer can only be built on Windows).

## Project structure

```
src/main/java/examscheduler/
  Main.java                  entry point, wires the services
  domain/                    Student, Course, Classroom, ExamDay, TimeSlot, ExamPeriod,
                             RoomAssignment, Exam, Schedule
  service/                   ExamSession, FileImporter, ImportResult, ClassroomAssigner,
                             ConstraintChecker, Scheduler, ScheduleBalancer, ScheduleResult,
                             ScheduleViewService, ScheduleExporter
  ui/                        Swing screens (MainWindow, panels, dialogs)
src/main/resources/help/     offline help shown inside the application
src/test/java/               tests (run with build.bat; no external libraries)
sample-data/                 the sample input files from the course
docs/                        user manual, wiki pages, clean-PC test checklist
```

The design follows our Milestone 2 Design Document (SE302_DesignDocument_2_5.pdf).

## Team

| Member | Main responsibility |
|---|---|
| Ece Aksüt | CSV import and validation, main window, student/course views, installer and release |
| Efe Çalışkan | Exam period settings, generation flow, classroom/day views, export, help and wiki |
| Selim Palanduz | Scheduling algorithm, constraint checker, domain model, integration |
| Azra Şevval Gören | Classroom assignment and room splitting, end-to-end testing, user manual |
| Deniz Karaman | No-solution handling, optimization (balancing), clean-PC installation test |
