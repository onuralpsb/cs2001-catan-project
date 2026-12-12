package edu.cs2001.catan.gui;

import java.awt.BorderLayout;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** In-app rules (HTML resource). */
final class RulesPanel extends JPanel {

    RulesPanel() {
        super(new BorderLayout());
        JEditorPane pane = new JEditorPane();
        pane.setEditable(false);
        pane.setContentType("text/html");
        try {
            // Read the page here rather than with setPage(URL), which loads HTML on a background
            // thread: the rules are then complete as soon as the panel exists (also in screenshots).
            pane.setText(loadRules());
        } catch (IOException e) {
            pane.setText("<html><body><h2>Rules could not be loaded</h2><p>" + SwingUiDialogs.escape(e.getMessage())
                    + "</p></body></html>");
        }
        pane.setCaretPosition(0); // start at the top, not at the end of the text
        add(new JScrollPane(pane), BorderLayout.CENTER);
    }

    private static String loadRules() throws IOException {
        try (InputStream in = RulesPanel.class.getResourceAsStream("rules.html")) {
            if (in == null) {
                throw new IOException("rules.html is missing from the application resources");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
