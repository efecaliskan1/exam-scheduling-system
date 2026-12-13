package examscheduler.ui;

import examscheduler.domain.Course;
import examscheduler.domain.Schedule;
import examscheduler.service.ExamSession;
import examscheduler.service.ScheduleViewService.CourseExamView;
import examscheduler.service.ScheduleViewService.RoomCount;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


final class CourseViewPanel extends ResultViewPanel<Course> {

    CourseViewPanel(ExamSession session) {
        super(session, "Course:", "Classroom", "Students", "Capacity");
    }

    @Override
    protected List<Course> items() {
        List<Course> list = new ArrayList<>(session.getCourses());
        list.sort(null);
        return list;
    }

    @Override
    protected List<Object[]> rows(Schedule schedule, Course course) {
        List<Object[]> rows = new ArrayList<>();
        views.getCourseExam(schedule, course).ifPresent(v -> {
            for (RoomCount rc : v.rooms()) {
                rows.add(new Object[] {rc.classroom(), rc.studentCount(), rc.capacity()});
            }
        });
        return rows;
    }

    @Override
    protected String summaryFor(Schedule schedule, Course course, int rowCount) {
        Optional<CourseExamView> v = views.getCourseExam(schedule, course);
        return v.map(x -> "Exam: " + x.day().getDate() + "  " + x.slot() + "  -  "
                        + course.getStudentCount() + " student(s) in " + rowCount + " room(s).")
                .orElse(" ");
    }
}
