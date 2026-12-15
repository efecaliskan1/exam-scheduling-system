# Input File Formats

Both files are plain UTF-8 text. The extension can be `.csv` or `.txt`. Blank lines are ignored.

## Course file

A course code on one line, then its registered student IDs in square brackets on the next line.
Quotes around IDs are optional (single or double).

```
CourseCode_01
['Std_ID_170', 'Std_ID_077', 'Std_ID_097']

CourseCode_02
['Std_ID_005', 'Std_ID_077']
```

Rejected when:

| Problem | Example message |
|---|---|
| Same course code twice | `Line 3: Duplicate course code CE101 (first defined on line 1).` |
| Empty student list | `Line 4: Course CE101 has no registered students.` |
| Same student twice in one course | `Line 2: Duplicate student S001 in CE101.` |
| Course code without a list | `Line 5: Missing enrollment list for course CE103.` |
| Broken list (missing `]`, unmatched quote, empty ID) | `Line 2: Unmatched quote in enrollment list.` |

A student may of course take several courses.

## Classroom file

An optional title line, then one classroom per line: `name;capacity`.

```
ALL OF THE CLASSROOMS; AND THEIR CAPACITIES IN THE SYSTEM
Classroom_01;40
Classroom_02;40
```

Rejected when:

| Problem | Example message |
|---|---|
| Capacity is zero, negative or not a whole number | `Line 3: Capacity must be a positive integer.` |
| Same room name twice | `Line 4: Duplicate classroom name R1 (first defined on line 2).` |
| Not exactly two fields | `Line 6: Expected exactly two fields: name;capacity.` |

Every problem in a file is listed at once. A rejected file changes nothing in the program.

## Export file

See [User Guide - Export](User-Guide#5-export).
