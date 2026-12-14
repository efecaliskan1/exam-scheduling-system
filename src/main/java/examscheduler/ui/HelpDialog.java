package examscheduler.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.event.HyperlinkEvent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * S10 - offline help shown inside the application (FR12). The help page is packaged in the
 * application JAR, so it works without Internet and is available at any time, even during
 * generation (the dialog is modeless).
 */
final class HelpDialog {

    static final String RESOURCE = "/help/help.html";

    private static JDialog open;

    private HelpDialog() {
    }

    static void show(Component parent) {
        if (open != null && open.isDisplayable()) {
            open.toFront();
            return;
        }
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, "Help - Exam Scheduling System", JDialog.ModalityType.MODELESS);

        JEditorPane pane = new JEditorPane();
        pane.setEditable(false);
        pane.setContentType("text/html");
        URL url = HelpDialog.class.getResource(RESOURCE);
        try {
            if (url == null) {
                throw new IOException("missing");
            }
            pane.setPage(url);
        } catch (IOException e) {
            pane.setText(fallbackText());
        }
        pane.addHyperlinkListener(e -> {
            if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED && e.getDescription() != null
                    && e.getDescription().startsWith("#")) {
                pane.scrollToReference(e.getDescription().substring(1));
            }
        });

        JScrollPane scroll = new JScrollPane(pane);
        scroll.setPreferredSize(new Dimension(720, 560));
        JButton close = new JButton("Close");
        close.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(close);

        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        content.add(scroll, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        open = dialog;
    }

    /** Used only if the help page cannot be loaded. */
    static String fallbackText() {
        try (InputStream in = HelpDialog.class.getResourceAsStream(RESOURCE)) {
            if (in != null) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (IOException ignored) {
            // fall through
        }
        return "<html><body><h2>Help</h2><p>1. Import the course file and the classroom file. "
                + "2. Add exam days and daily time slots. 3. Click Generate Schedule. "
                + "4. Use the four view tabs. 5. Export the schedule from the File menu.</p></body></html>";
    }
}
