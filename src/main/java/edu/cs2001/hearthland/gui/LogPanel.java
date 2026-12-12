package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.GameState;

import java.awt.BorderLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Read-only game log. */
final class LogPanel extends JPanel {

    final JTextArea area = new JTextArea();

    LogPanel() {
        super(new BorderLayout());
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Palette.BODY.deriveFont(13f));
        add(new JScrollPane(area), BorderLayout.CENTER);
    }

    void setState(GameState state) {
        StringBuilder sb = new StringBuilder();
        if (state != null) {
            for (String line : state.getLog()) {
                sb.append(line).append('\n');
            }
        }
        area.setText(sb.toString());
        area.setCaretPosition(area.getDocument().getLength());
    }
}
