package edu.cs2001.hearthland.gui;

import java.awt.BorderLayout;
import java.io.IOException;
import java.net.URL;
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
        URL url = RulesPanel.class.getResource("rules.html");
        try {
            if (url == null) {
                throw new IOException("rules.html is missing from the application resources");
            }
            pane.setPage(url);
        } catch (IOException e) {
            pane.setText("<html><body><h2>Rules could not be loaded</h2><p>" + SwingUiDialogs.escape(e.getMessage())
                    + "</p></body></html>");
        }
        add(new JScrollPane(pane), BorderLayout.CENTER);
    }
}
