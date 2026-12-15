# Exam Scheduling System

Welcome to the wiki of the **Exam Scheduling System**, a Windows desktop application that builds
examination timetables for the Student Affairs Office.

![Course view](images/course-view.png)

## What it does

1. Reads two plain-text files: the course list with registered students, and the classroom list
   with capacities.
2. Lets you choose the exam days and the daily time slots.
3. Generates a schedule that respects every rule (no clashes, no back-to-back exams, at most two
   exams per student per day, room capacities).
4. Shows the result per student, course, classroom and day, and exports it to Excel-compatible CSV.

## Pages

- [Installation](Installation)
- [User Guide](User-Guide)
- [Input File Formats](Input-File-Formats)
- [Architecture](Architecture)

## Download

The setup file is on the [Releases](../releases) page: `ExamSchedulingSystem-1.0.0.exe`.
It installs the program, its own Java runtime, the help document, the user manual and sample data.

## Team 5

Ece Aksüt · Efe Çalışkan · Azra Şevval Gören · Deniz Karaman · Selim Palanduz
