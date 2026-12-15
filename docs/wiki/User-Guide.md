# User Guide

The same information is available inside the program: **Help > Help Contents** or **F1**.

## 1. Import the input files

On the **Setup** tab:

- **Import Courses...** - choose the course file (see [Input File Formats](Input-File-Formats)).
- **Import Classrooms...** - choose the classroom file.

If a file has problems, a dialog lists every problem with its line number. Nothing is changed;
correct the file and import it again. Importing a new valid file replaces the old data and clears
the current schedule.

## 2. Set the examination period

- **Exam days:** type a start date (`YYYY-MM-DD`), choose how many consecutive days, click
  **Add Day(s)**. Select holidays or weekends and click **Remove Selected**.
- **Time slots:** type start and end (`HH:mm`), click **Add Slot**. The same slots are used on
  every day. Slots must not overlap; touching slots (10:00-11:00 and 11:00-12:00) are fine.

## 3. Generate

Click **Generate Schedule**. It is enabled when both files are imported and there is at least one
day and one slot. With the sample data (20 courses, 10 rooms, 10 days x 4 slots) it takes well
under a second; the search is limited to about 10 seconds.

If no schedule is found, the program explains why and offers **Edit Exam Period**, **Try Again**
and **Close**. Adding days or slots usually helps. If a course has more students than all rooms
together, adding days cannot help: check the classroom file.

## 4. View the result

| Tab | Shows |
|---|---|
| Student View | type a student ID and press Enter: each exam with date, time and the student's own room |
| Course View | the course's exam time and the number of students in each room |
| Classroom View | every exam in a room; tick *Show free slots* to see availability |
| Day View | each slot of a day with its courses and rooms |

## 5. Export

**File > Export Schedule...** (Ctrl+E) saves a CSV file:

```
CourseCode,ExamDate,StartTime,EndTime,Classrooms
CourseCode_01,2027-01-04,09:00,10:30,Classroom_01
```

Rooms of a split exam are separated by `;`. The file opens in Excel or LibreOffice Calc.

## Good to know

- Nothing is saved automatically. Import the files again the next time you open the program,
  and export the schedule if you want to keep it.
- Every change to files, days or slots clears the schedule; generate again afterwards.
