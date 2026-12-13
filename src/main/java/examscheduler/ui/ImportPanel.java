package examscheduler.ui;

import examscheduler.domain.Classroom;
import examscheduler.domain.Course;
import examscheduler.service.ExamSession;
import examscheduler.service.FileImporter;
import examscheduler.service.ImportResult;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

final class ImportPanel extends JPanel {

    private final ExamSession session;
    private final Runnable onChange;
    private final FileImporter importer = new FileImporter();
    private final JFileChooser chooser = new JFileChooser();

    private final JButton courseButton = new JButton("Import Courses...");
    private final JButton roomButton = new JButton("Import Classrooms...");
    private final JLabel courseStatus = new JLabel("Not imported");
    private final JLabel roomStatus = new JLabel("Not imported");

    ImportPanel(ExamSession session, Runnable onChange) {
        super(new GridBagLayout());
        this.session = session;
        this.onChange = onChange;
        setBorder(UiSupport.section("1. Input files"));
        chooser.setFileFilter(new FileNameExtensionFilter("Text and CSV files (*.csv, *.txt)", "csv", "txt"));
        chooser.setAcceptAllFileFilterUsed(true);

        courseButton.setMnemonic('C');
        roomButton.setMnemonic('R');
        courseButton.setToolTipText("Course codes, each followed by a [list] of registered student IDs");
        roomButton.setToolTipText("One classroom per line: name;capacity");
        courseButton.addActionListener(e -> importCourses());
        roomButton.addActionListener(e -> importClassrooms());

        addRow(0, "Course file:", courseStatus, courseButton);
        addRow(1, "Classroom file:", roomStatus, roomButton);
    }

    private void addRow(int row, String title, JLabel status, JButton button) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(3, 3, 3, 8);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        add(new JLabel(title), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        add(status, c);
        c.gridx = 2;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        add(button, c);
    }

    void importCourses() {
        Path file = choose("Select Course File");
        if (file == null) {
            return;
        }
        ImportResult<List<Course>> result = importer.importCourses(file);
        if (!result.isSuccess()) {
            ImportErrorDialog.show(this, file.getFileName().toString(), result.getErrors());
            return; // accepted data unchanged (FR16)
        }
        List<Course> courses = result.getData().orElseThrow();
        session.setCourses(courses); // clears the old schedule (FR19)
        courseStatus.setText(courses.size() + " courses, " + session.getStudents().size()
                + " students  (" + file.getFileName() + ")");
        onChange.run();
    }

    void importClassrooms() {
        Path file = choose("Select Classroom File");
        if (file == null) {
            return;
        }
        ImportResult<List<Classroom>> result = importer.importClassrooms(file);
        if (!result.isSuccess()) {
            ImportErrorDialog.show(this, file.getFileName().toString(), result.getErrors());
            return;
        }
        List<Classroom> rooms = result.getData().orElseThrow();
        session.setClassrooms(rooms);
        long seats = rooms.stream().mapToLong(Classroom::getCapacity).sum();
        roomStatus.setText(rooms.size() + " classrooms, " + seats + " seats  (" + file.getFileName() + ")");
        onChange.run();
    }

    private Path choose(String title) {
        chooser.setDialogTitle(title);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = chooser.getSelectedFile();
        return f == null ? null : f.toPath();
    }

    void setLocked(boolean locked) {
        courseButton.setEnabled(!locked);
        roomButton.setEnabled(!locked);
    }
}
