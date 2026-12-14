package examscheduler.ui;

import examscheduler.domain.Classroom;
import examscheduler.domain.Schedule;
import examscheduler.service.ExamSession;
import examscheduler.service.ScheduleBalancer;
import examscheduler.service.ScheduleResult;
import examscheduler.service.Scheduler;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Optional;

public final class MainWindow extends JFrame implements GenerationController.Host {

    private static final int SETUP_TAB = 0;
    private static final int FIRST_VIEW_TAB = 1;

    private final ExamSession session = new ExamSession();
    private final ImportPanel importPanel;
    private final PeriodPanel periodPanel;
    private final GenerationController generation;
    private final ExportAction exportAction;
    private final List<ResultViewPanel<?>> views;

    private final JTabbedPane tabs = new JTabbedPane();
    private final JButton generateButton = new JButton("Generate Schedule");
    private final JButton exportButton = new JButton("Export...");
    private final JLabel status = new JLabel(" ");
    private final JLabel resultLabel = new JLabel(" ");
    private final JProgressBar progress = new JProgressBar();

    private JMenuItem importCoursesItem;
    private JMenuItem importRoomsItem;
    private JMenuItem exportItem;

    public MainWindow(Scheduler scheduler) {
        super("Exam Scheduling System - Student Affairs Office");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        importPanel = new ImportPanel(session, this::inputsChanged);
        periodPanel = new PeriodPanel(session, this::inputsChanged);
        generation = new GenerationController(this, session, scheduler);
        exportAction = new ExportAction(this, session);
        views = List.of(new StudentViewPanel(session), new CourseViewPanel(session),
                new ClassroomViewPanel(session), new DayViewPanel(session));

        tabs.addTab("Setup", buildSetupTab());
        tabs.addTab("Student View", views.get(0));
        tabs.addTab("Course View", views.get(1));
        tabs.addTab("Classroom View", views.get(2));
        tabs.addTab("Day View", views.get(3));
        tabs.setMnemonicAt(0, KeyEvent.VK_S);

        JPanel root = new JPanel(new BorderLayout());
        root.add(tabs, BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
        setContentPane(root);
        setJMenuBar(buildMenuBar());

        generateButton.setMnemonic('G');
        generateButton.addActionListener(e -> generation.generate());
        exportButton.addActionListener(e -> exportAction.export());

        refreshState();
        setMinimumSize(new Dimension(860, 600));
        pack();
        setSize(new Dimension(1000, 700));
        setLocationRelativeTo(null);
    }

    private JComponent buildSetupTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(importPanel, BorderLayout.NORTH);
        panel.add(periodPanel, BorderLayout.CENTER);

        JPanel gen = new JPanel(new BorderLayout(8, 4));
        gen.setBorder(UiSupport.section("3. Generate"));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        generateButton.setFont(generateButton.getFont().deriveFont(Font.BOLD));
        buttons.add(generateButton);
        buttons.add(exportButton);
        progress.setIndeterminate(true);
        progress.setVisible(false);
        progress.setPreferredSize(new Dimension(160, progress.getPreferredSize().height));
        buttons.add(progress);
        gen.add(buttons, BorderLayout.NORTH);
        gen.add(resultLabel, BorderLayout.CENTER);
        panel.add(gen, BorderLayout.SOUTH);
        return panel;
    }

    private JComponent buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, getBackground().darker()),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        bar.add(status, BorderLayout.CENTER);
        return bar;
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");
        file.setMnemonic('F');
        importCoursesItem = item("Import Courses...", e -> {
            tabs.setSelectedIndex(SETUP_TAB);
            importPanel.importCourses();
        });
        importRoomsItem = item("Import Classrooms...", e -> {
            tabs.setSelectedIndex(SETUP_TAB);
            importPanel.importClassrooms();
        });
        exportItem = item("Export Schedule...", e -> exportAction.export());
        exportItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK));
        file.add(importCoursesItem);
        file.add(importRoomsItem);
        file.addSeparator();
        file.add(exportItem);
        file.addSeparator();
        file.add(item("Exit", e -> dispose()));

        JMenu help = new JMenu("Help");
        help.setMnemonic('H');
        JMenuItem contents = item("Help Contents", e -> HelpDialog.show(this));
        contents.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0));
        help.add(contents);
        help.add(item("About", e -> JOptionPane.showMessageDialog(this,
                "Exam Scheduling System 1.0\nSE302 - Section 2 - Team 5\n\n"
                        + "Ece Aksüt, Efe Çalışkan, Azra Şevval Gören, Deniz Karaman, Selim Palanduz",
                "About", JOptionPane.INFORMATION_MESSAGE)));
        bar.add(file);
        bar.add(help);
        return bar;
    }

    private static JMenuItem item(String text, java.util.function.Consumer<ActionEvent> action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(action::accept);
        return item;
    }

    private void inputsChanged() {
        resultLabel.setText(" ");
        refreshState();
    }

    void refreshState() {
        boolean busy = generation.isRunning();
        boolean hasSchedule = session.getSchedule().isPresent();

        importPanel.setLocked(busy);
        periodPanel.setLocked(busy);
        importCoursesItem.setEnabled(!busy);
        importRoomsItem.setEnabled(!busy);
        generateButton.setEnabled(!busy && session.isReadyToGenerate());
        exportButton.setEnabled(!busy && hasSchedule);
        exportItem.setEnabled(!busy && hasSchedule);
        for (int i = FIRST_VIEW_TAB; i < tabs.getTabCount(); i++) {
            tabs.setEnabledAt(i, !busy && hasSchedule);
        }
        if (!tabs.isEnabledAt(tabs.getSelectedIndex())) {
            tabs.setSelectedIndex(SETUP_TAB);
        }
        views.forEach(ResultViewPanel::refresh);
        status.setText(statusText(busy));
    }

    private String statusText(boolean busy) {
        int courses = session.getCourses().size();
        int students = courses == 0 ? 0 : session.getStudents().size();
        List<Classroom> rooms = session.getClassrooms();
        long seats = rooms.stream().mapToLong(Classroom::getCapacity).sum();
        String scheduleState = busy ? "generating..."
                : session.getSchedule().map(s -> "valid (" + s.size() + " exams)").orElse("not generated");
        return "Courses: " + courses + " (" + students + " students)   |   Classrooms: " + rooms.size()
                + " (" + seats + " seats)   |   Exam days: " + session.getPeriod().getDays().size()
                + "   |   Slots per day: " + session.getPeriod().getSlots().size()
                + "   |   Schedule: " + scheduleState;
    }


    @Override
    public Component component() {
        return this;
    }

    @Override
    public void setBusy(boolean busy) {
        progress.setVisible(busy);
        if (busy) {
            resultLabel.setText("Generating schedule...");
        }
        refreshState();
    }

    @Override
    public void generationFinished(ScheduleResult result, long elapsedMillis) {
        refreshState();
        if (result.isSuccess()) {
            Optional<Schedule> s = result.getSchedule();
            int exams = s.map(Schedule::size).orElse(0);
            int spread = s.map(x -> ScheduleBalancer.dailySpread(x, session.getPeriod())).orElse(0);
            resultLabel.setText(String.format(
                    "Schedule generated in %.1f s: %d exams over %d days (busiest minus quietest day: %d).",
                    elapsedMillis / 1000.0, exams, session.getPeriod().getDays().size(), spread));
            tabs.setSelectedIndex(FIRST_VIEW_TAB + 1); // Course View
        } else {
            resultLabel.setText(result.getErrorMessage());
        }
    }

    @Override
    public void showPeriodSettings() {
        tabs.setSelectedIndex(SETUP_TAB);
        periodPanel.requestFocusInWindow();
    }
}
