# Architecture

The application is one local Java 17 process with a Swing user interface. All data lives in memory
(`ExamSession`); input and output are local files. The design is described in detail in our
Milestone 2 Design Document.

```
MainWindow (Swing)
  ├─ ImportPanel ──────────► FileImporter ──► ImportResult
  ├─ PeriodPanel ──────────► ExamSession (courses, classrooms, ExamPeriod, current Schedule)
  ├─ GenerationController ─► Scheduler.generate(session) ──► ScheduleResult
  │                              ├─ ConstraintChecker  canPlace() / validate()
  │                              ├─ ClassroomAssigner  prepare() / tryAssign()
  │                              └─ ScheduleBalancer   improve()  (optional FR31)
  ├─ 4 view panels ────────► ScheduleViewService (read-only)
  └─ ExportAction ─────────► ScheduleExporter (CSV)
```

## Scheduling algorithm

1. **Checks:** both files and at least one day and slot (FR18); no course larger than all rooms.
2. **Search:** backtracking with forward checking. At each step the course with the fewest valid
   (day, slot) candidates is placed next; ties: more conflicting courses, more students, course code.
   Candidates on the least-loaded day are tried first.
3. **Rules:** `ConstraintChecker.canPlace()` - no same-slot exam, no consecutive slots on the same
   day, at most two exams per day per student. `ClassroomAssigner.tryAssign()` - fewest rooms,
   largest first, smallest adequate last room, rooms already used in that slot are excluded.
4. **Final gate:** `validate()` re-checks every rule on the complete schedule.
5. **Balancing:** single-exam moves that strictly reduce (busiest day - quietest day), each move
   fully validated, within the time budget.
6. **Time budget:** search 8 s, whole algorithm 9 s, from one `System.nanoTime()` start (NFR7).

Measured on the sample data (20 courses, 239 students, 10 rooms, 10 days x 4 slots): about 50 ms.

## Packages

| Package | Contents |
|---|---|
| `examscheduler.domain` | immutable value objects and the `Schedule` with its indexes |
| `examscheduler.service` | import, scheduling, validation, views, export |
| `examscheduler.ui` | Swing screens; never calls the checker or assigner directly |
