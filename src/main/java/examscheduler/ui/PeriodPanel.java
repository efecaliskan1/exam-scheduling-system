package examscheduler.ui;

import examscheduler.domain.ExamDay;
import examscheduler.domain.ExamPeriod;
import examscheduler.domain.TimeSlot;
import examscheduler.service.ExamSession;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * S03 - examination days and the daily time slots shared by every day (FR4, FR5, FR17, FR19).
 * Invalid edits are rejected with a message and leave the accepted period unchanged.
 */
final class PeriodPanel extends JPanel {

    static final String BAD_DATE = "Enter the date as YYYY-MM-DD, for example 2027-01-04.";
    static final String BAD_TIME = "Enter times as HH:mm, for example 09:00.";
    static final String BAD_INTERVAL = "End time must be later than start time.";

    private final ExamSession session;
    private final Runnable onChange;

    private final JTextField dateField = new JTextField(LocalDate.now().plusDays(14).toString(), 10);
    private final JSpinner dayCount = new JSpinner(new SpinnerNumberModel(1, 1, 60, 1));
    private final JTextField startField = new JTextField("09:00", 5);
    private final JTextField endField = new JTextField("10:30", 5);
    private final DefaultListModel<ExamDay> dayModel = new DefaultListModel<>();
    private final DefaultListModel<TimeSlot> slotModel = new DefaultListModel<>();
    private final JList<ExamDay> dayList = new JList<>(dayModel);
    private final JList<TimeSlot> slotList = new JList<>(slotModel);
    private final List<java.awt.Component> editors = new ArrayList<>();

    PeriodPanel(ExamSession session, Runnable onChange) {
        super(new GridLayout(1, 2, 10, 0));
        this.session = session;
        this.onChange = onChange;
        setBorder(UiSupport.section("2. Examination period"));
        add(buildDaysPanel());
        add(buildSlotsPanel());
        reload();
    }

    private JPanel buildDaysPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.add(new JLabel("Exam days (any dates; gaps and holidays allowed)"), BorderLayout.NORTH);

        JButton add = new JButton("Add Day(s)");
        JButton remove = new JButton("Remove Selected");
        add.addActionListener(e -> addDays());
        remove.addActionListener(e -> removeDays());
        dateField.addActionListener(e -> addDays());

        JPanel input = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        input.add(new JLabel("Start date:"));
        input.add(dateField);
        input.add(new JLabel("Count:"));
        input.add(dayCount);
        input.add(add);

        JPanel south = new JPanel(new BorderLayout());
        south.add(input, BorderLayout.NORTH);
        south.add(remove, BorderLayout.EAST);

        dayList.setCellRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                   boolean selected, boolean focus) {
                ExamDay d = (ExamDay) value;
                String text = d.getDate() + "  " + capitalize(d.getDate().getDayOfWeek().toString());
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        panel.add(new JScrollPane(dayList), BorderLayout.CENTER);
        panel.add(south, BorderLayout.SOUTH);
        editors.addAll(List.of(dateField, dayCount, add, remove, dayList));
        return panel;
    }

    private JPanel buildSlotsPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.add(new JLabel("Daily time slots (same on every exam day)"), BorderLayout.NORTH);

        JButton add = new JButton("Add Slot");
        JButton remove = new JButton("Remove Selected");
        add.addActionListener(e -> addSlot());
        remove.addActionListener(e -> removeSlots());
        endField.addActionListener(e -> addSlot());

        JPanel input = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        input.add(new JLabel("Start:"));
        input.add(startField);
        input.add(new JLabel("End:"));
        input.add(endField);
        input.add(add);

        JPanel south = new JPanel(new BorderLayout());
        south.add(input, BorderLayout.NORTH);
        south.add(remove, BorderLayout.EAST);

        panel.add(new JScrollPane(slotList), BorderLayout.CENTER);
        panel.add(south, BorderLayout.SOUTH);
        editors.addAll(List.of(startField, endField, add, remove, slotList));
        return panel;
    }

    private void addDays() {
        LocalDate first;
        try {
            first = LocalDate.parse(dateField.getText().strip());
        } catch (DateTimeParseException ex) {
            UiSupport.error(this, "Invalid Date", BAD_DATE);
            return;
        }
        int count = (Integer) dayCount.getValue();
        List<ExamDay> toAdd = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ExamDay d = new ExamDay(first.plusDays(i));
            if (session.getPeriod().getDays().contains(d)) {
                UiSupport.error(this, "Invalid Exam Period", ExamPeriod.INVALID_PERIOD_MESSAGE);
                return; // nothing added (FR17)
            }
            toAdd.add(d);
        }
        toAdd.forEach(session::addDay);
        dateField.setText(first.plusDays(count).toString());
        changed();
    }

    private void removeDays() {
        List<ExamDay> selected = dayList.getSelectedValuesList();
        if (selected.isEmpty()) {
            return;
        }
        selected.forEach(session::removeDay);
        changed();
    }

    private void addSlot() {
        LocalTime start;
        LocalTime end;
        try {
            start = LocalTime.parse(startField.getText().strip(), TimeSlot.FORMAT);
            end = LocalTime.parse(endField.getText().strip(), TimeSlot.FORMAT);
        } catch (DateTimeParseException ex) {
            UiSupport.error(this, "Invalid Time", BAD_TIME);
            return;
        }
        if (!end.isAfter(start)) {
            UiSupport.error(this, "Invalid Time Slot", BAD_INTERVAL);
            return;
        }
        try {
            session.addSlot(new TimeSlot(start, end));
        } catch (IllegalArgumentException ex) {
            UiSupport.error(this, "Invalid Exam Period", ExamPeriod.INVALID_PERIOD_MESSAGE);
            return;
        }
        // Suggest the next slot with the same length, starting 30 minutes after this one.
        long minutes = java.time.Duration.between(start, end).toMinutes();
        LocalTime nextStart = end.plusMinutes(30);
        if (nextStart.isAfter(end)) {
            startField.setText(nextStart.format(TimeSlot.FORMAT));
            endField.setText(nextStart.plusMinutes(minutes).format(TimeSlot.FORMAT));
        }
        changed();
    }

    private void removeSlots() {
        List<TimeSlot> selected = slotList.getSelectedValuesList();
        if (selected.isEmpty()) {
            return;
        }
        selected.forEach(session::removeSlot);
        changed();
    }

    private void changed() {
        reload();
        onChange.run();
    }

    /** Shows the accepted period. */
    void reload() {
        dayModel.clear();
        session.getPeriod().getDays().forEach(dayModel::addElement);
        slotModel.clear();
        session.getPeriod().getSlots().forEach(slotModel::addElement);
    }

    void setLocked(boolean locked) {
        editors.forEach(c -> c.setEnabled(!locked));
    }

    private static String capitalize(String s) {
        return s.charAt(0) + s.substring(1).toLowerCase();
    }
}
