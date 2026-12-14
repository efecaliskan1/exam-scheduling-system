package examscheduler.ui;

import examscheduler.service.ScheduleResult;

import javax.swing.JOptionPane;
import java.awt.Component;

/**
 * S05 - generation failure feedback (FR29, FR30). Shows the Scheduler's English message verbatim
 * and offers recovery actions. Nothing is changed automatically and no partial schedule is shown.
 */
final class FailureDialog {

    /** The user's choice in the dialog. */
    enum Choice { EDIT_PERIOD, TRY_AGAIN, CLOSE }

    private FailureDialog() {
    }

    static Choice show(Component parent, ScheduleResult result, boolean canTryAgain) {
        String message = result.getErrorMessage();
        String hint;
        if (ScheduleResult.CAPACITY_SHORTAGE.equals(message)) {
            hint = "Adding exam days alone cannot add seats. Check the classroom file and import it again.";
        } else if (ScheduleResult.MISSING_INPUT.equals(message)) {
            hint = "Use the Input files and Examination period sections on the Setup tab.";
        } else if (result.suggestsPeriodExtension()) {
            hint = "This does not prove that no schedule exists. No rule was relaxed.";
        } else {
            hint = "No schedule was published. You can try again or change the exam period.";
        }
        String html = "<html><body style='width:360px'><b>" + escape(message) + "</b><br><br>"
                + escape(hint) + "</body></html>";

        Object[] options = canTryAgain
                ? new Object[] {"Edit Exam Period", "Try Again", "Close"}
                : new Object[] {"Edit Exam Period", "Close"};
        int answer = JOptionPane.showOptionDialog(parent, html, "No Valid Schedule",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[0]);
        if (answer == 0) {
            return Choice.EDIT_PERIOD;
        }
        if (canTryAgain && answer == 1) {
            return Choice.TRY_AGAIN;
        }
        return Choice.CLOSE;
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
