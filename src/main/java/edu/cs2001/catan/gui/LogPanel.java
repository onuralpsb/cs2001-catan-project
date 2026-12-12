package edu.cs2001.catan.gui;

import edu.cs2001.catan.model.GameState;

import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Read-only game log. */
final class LogPanel extends JPanel {

    final JTextArea area = new JTextArea();
    private final JComboBox<JournalView> views = new JComboBox<>(JournalView.values());
    private GameState current;

    LogPanel() {
        super(new BorderLayout());
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Palette.BODY.deriveFont(13f));
        views.getAccessibleContext().setAccessibleName("Journal view");
        views.addActionListener(event -> refresh());
        add(views, BorderLayout.NORTH);
        add(new JScrollPane(area), BorderLayout.CENTER);
    }

    void setState(GameState state) {
        current = state;
        refresh();
    }

    private void refresh() {
        JournalView view = (JournalView) views.getSelectedItem();
        area.setText(view.render(current == null ? List.of() : current.getLog()));
        area.setCaretPosition(view == JournalView.HISTORY ? area.getDocument().getLength() : 0);
    }
}
