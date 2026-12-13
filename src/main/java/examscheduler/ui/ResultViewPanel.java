package examscheduler.ui;

import examscheduler.domain.Schedule;
import examscheduler.service.ExamSession;
import examscheduler.service.ScheduleViewService;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Optional;

abstract class ResultViewPanel<T> extends JPanel {

    static final String NO_SCHEDULE = "Generate a schedule to view results.";
    static final String NO_MATCH = "No matching record.";

    protected final ExamSession session;
    protected final ScheduleViewService views = new ScheduleViewService();

    private final JComboBox<T> selector = new JComboBox<>();
    private final DefaultTableModel model;
    private final JLabel message = new JLabel("", SwingConstants.CENTER);
    private final JLabel summary = new JLabel(" ");
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private boolean updating;

    protected ResultViewPanel(ExamSession session, String selectorLabel, String... columns) {
        super(new BorderLayout(8, 8));
        this.session = session;
        this.model = UiSupport.readOnlyModel(columns);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JLabel label = new JLabel(selectorLabel);
        label.setLabelFor(selector);
        selector.setPreferredSize(new Dimension(220, selector.getPreferredSize().height));
        top.add(label);
        top.add(selector);
        addExtraControls(top);

        JTable table = UiSupport.table(model);
        body.add(new JScrollPane(table), "table");
        body.add(message, "message");

        add(top, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
        add(summary, BorderLayout.SOUTH);

        selector.addActionListener(e -> {
            if (!updating) {
                showSelection();
            }
        });
    }

    protected void makeSearchable() {
        selector.setEditable(true);
    }

    protected void addExtraControls(JPanel top) {
    }

    protected abstract List<T> items();

    protected abstract List<Object[]> rows(Schedule schedule, T item);

    protected String summaryFor(Schedule schedule, T item, int rowCount) {
        return rowCount + " row(s)";
    }

    public void refresh() {
        Optional<Schedule> schedule = session.getSchedule();
        updating = true;
        Object previous = selector.getSelectedItem();
        selector.removeAllItems();
        if (schedule.isPresent()) {
            for (T item : items()) {
                selector.addItem(item);
            }
            T match = resolve(previous);
            if (match != null) {
                selector.setSelectedItem(match);
            }
        }
        selector.setEnabled(schedule.isPresent());
        updating = false;
        showSelection();
    }

    protected final void showSelection() {
        Optional<Schedule> schedule = session.getSchedule();
        if (schedule.isEmpty()) {
            showMessage(NO_SCHEDULE);
            return;
        }
        T item = resolve(selector.getSelectedItem());
        if (item == null) {
            showMessage(NO_MATCH);
            return;
        }
        model.setRowCount(0);
        List<Object[]> rows = rows(schedule.get(), item);
        for (Object[] row : rows) {
            model.addRow(row);
        }
        summary.setText(summaryFor(schedule.get(), item, rows.size()));
        cards.show(body, "table");
    }

    private void showMessage(String text) {
        model.setRowCount(0);
        message.setText(text);
        summary.setText(" ");
        cards.show(body, "message");
    }

    private T resolve(Object selection) {
        if (selection == null) {
            return null;
        }
        String text = selection.toString().strip();
        for (int i = 0; i < selector.getItemCount(); i++) {
            T item = selector.getItemAt(i);
            if (item.equals(selection) || item.toString().equalsIgnoreCase(text)) {
                return item;
            }
        }
        return null;
    }
}
