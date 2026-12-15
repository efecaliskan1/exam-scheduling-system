package examscheduler;

import examscheduler.service.ClassroomAssigner;
import examscheduler.service.ConstraintChecker;
import examscheduler.service.Scheduler;
import examscheduler.ui.MainWindow;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Entry point: wires the services together and opens the main window. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        // An unexpected error is reported in a dialog; the application keeps running (NFR8).
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(null,
                        "An unexpected error occurred: " + error.getClass().getSimpleName()
                                + (error.getMessage() == null ? "" : " - " + error.getMessage()),
                        "Unexpected Error", JOptionPane.ERROR_MESSAGE)));

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ignored) {
                // the default Swing look and feel is fine
            }
            Scheduler scheduler = new Scheduler(new ConstraintChecker(), new ClassroomAssigner());
            new MainWindow(scheduler).setVisible(true);
        });
    }
}
