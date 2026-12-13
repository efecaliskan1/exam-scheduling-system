package examscheduler.ui;

import examscheduler.domain.Classroom;
import examscheduler.domain.Schedule;
import examscheduler.service.ExamSession;
import examscheduler.service.ScheduleViewService.ClassroomSlotRow;

import javax.swing.JCheckBox;
import javax.swing.JPanel;
import java.util.ArrayList;
import java.util.List;

/** S08 - exams held in one classroom; free slots can be shown too (FR9). */
final class ClassroomViewPanel extends ResultViewPanel<Classroom> {

    private JCheckBox showFree;

    ClassroomViewPanel(ExamSession session) {
        super(session, "Classroom:", "Date", "Time", "Course", "Students");
    }

    @Override
    protected void addExtraControls(JPanel top) {
        showFree = new JCheckBox("Show free slots");
        showFree.addActionListener(e -> showSelection());
        top.add(showFree);
    }

    @Override
    protected List<Classroom> items() {
        List<Classroom> list = new ArrayList<>(session.getClassrooms());
        list.sort(null);
        return list;
    }

    @Override
    protected List<Object[]> rows(Schedule schedule, Classroom room) {
        List<Object[]> rows = new ArrayList<>();
        boolean includeFree = showFree != null && showFree.isSelected();
        for (ClassroomSlotRow r : views.getClassroomSchedule(schedule, room, session.getPeriod(), includeFree)) {
            rows.add(new Object[] {r.day().getDate(), r.slot().toString(),
                    r.isFree() ? "(free)" : r.courseCode(), r.isFree() ? "" : r.studentCount()});
        }
        return rows;
    }

    @Override
    protected String summaryFor(Schedule schedule, Classroom room, int rowCount) {
        long used = views.getClassroomSchedule(schedule, room, session.getPeriod(), false).size();
        return room.getName() + " (capacity " + room.getCapacity() + ") is used in " + used + " slot(s).";
    }
}
