package examscheduler.ui;

import examscheduler.domain.Schedule;
import examscheduler.service.ExamSession;
import examscheduler.service.ScheduleExporter;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** S11 - saves the current validated schedule as a CSV file that opens in a spreadsheet (FR11). */
final class ExportAction {

    static final String WRITE_FAILED = "The schedule could not be saved to this location. Choose another path.";

    private final Component parent;
    private final ExamSession session;
    private final ScheduleExporter exporter = new ScheduleExporter();
    private final JFileChooser chooser = new JFileChooser();

    ExportAction(Component parent, ExamSession session) {
        this.parent = parent;
        this.session = session;
        chooser.setDialogTitle("Export Schedule");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV file (*.csv)", "csv"));
        chooser.setSelectedFile(new File("exam_schedule.csv"));
    }

    void export() {
        Optional<Schedule> schedule = session.getSchedule();
        if (schedule.isEmpty()) {
            UiSupport.info(parent, "Export Schedule", ResultViewPanel.NO_SCHEDULE);
            return;
        }
        while (true) {
            if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
                return;
            }
            Path target = chooser.getSelectedFile().toPath();
            if (!target.getFileName().toString().toLowerCase().endsWith(".csv")) {
                target = target.resolveSibling(target.getFileName() + ".csv");
            }
            if (Files.exists(target)) {
                int answer = JOptionPane.showConfirmDialog(parent,
                        target.getFileName() + " already exists. Replace it?", "Confirm Overwrite",
                        JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (answer != JOptionPane.YES_OPTION) {
                    continue;
                }
            }
            try {
                exporter.exportToFile(schedule.get(), target);
                UiSupport.info(parent, "Export Schedule", "The schedule was saved to " + target + ".");
                return;
            } catch (IOException | RuntimeException ex) {
                UiSupport.error(parent, "Export Failed", WRITE_FAILED); // schedule stays available
            }
        }
    }
}
