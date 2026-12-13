package examscheduler.ui;

import examscheduler.domain.ExamDay;
import examscheduler.domain.Schedule;
import examscheduler.service.ExamSession;
import examscheduler.service.ScheduleViewService.DaySlotRow;

import java.util.ArrayList;
import java.util.List;

/** S09 - all exams of one day grouped by time slot, with their classrooms (FR10). */
final class DayViewPanel extends ResultViewPanel<ExamDay> {

    DayViewPanel(ExamSession session) {
        super(session, "Exam day:", "Time", "Course", "Classrooms", "Students");
    }

    @Override
    protected List<ExamDay> items() {
        return session.getPeriod().getDays();
    }

    @Override
    protected List<Object[]> rows(Schedule schedule, ExamDay day) {
        List<Object[]> rows = new ArrayList<>();
        for (DaySlotRow r : views.getDaySchedule(schedule, day, session.getPeriod())) {
            rows.add(new Object[] {r.slot().toString(),
                    r.isFree() ? "(free)" : r.courseCode(),
                    String.join(", ", r.classrooms()),
                    r.isFree() ? "" : r.studentCount()});
        }
        return rows;
    }

    @Override
    protected String summaryFor(Schedule schedule, ExamDay day, int rowCount) {
        String weekday = day.getDate().getDayOfWeek().toString();
        weekday = weekday.charAt(0) + weekday.substring(1).toLowerCase();
        return day.getDate() + " (" + weekday + "): " + schedule.examCount(day) + " exam(s).";
    }
}
