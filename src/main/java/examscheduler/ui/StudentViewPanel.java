package examscheduler.ui;

import examscheduler.domain.Schedule;
import examscheduler.domain.Student;
import examscheduler.service.ExamSession;
import examscheduler.service.ScheduleViewService.StudentExamRow;

import java.util.ArrayList;
import java.util.List;


final class StudentViewPanel extends ResultViewPanel<Student> {

    StudentViewPanel(ExamSession session) {
        super(session, "Student ID:", "Course", "Date", "Time", "Classroom");
        makeSearchable();
    }

    @Override
    protected List<Student> items() {
        return session.getStudents();
    }

    @Override
    protected List<Object[]> rows(Schedule schedule, Student student) {
        List<Object[]> rows = new ArrayList<>();
        for (StudentExamRow r : views.getStudentSchedule(schedule, student)) {
            rows.add(new Object[] {r.courseCode(), r.day().getDate(), r.slot().toString(), r.classroom()});
        }
        return rows;
    }

    @Override
    protected String summaryFor(Schedule schedule, Student student, int rowCount) {
        return "Student " + student.getId() + " has " + rowCount + " exam(s).";
    }
}
