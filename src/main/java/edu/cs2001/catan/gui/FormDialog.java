package edu.cs2001.catan.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

/** Modal dialog skeleton shared by the trade, bank, card and decision dialogs: rows, a status line and buttons. */
class FormDialog extends JDialog {

    final JPanel body = new JPanel(new GridBagLayout());
    final JLabel status = new JLabel(" ");
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    private int rows;

    FormDialog(Component parent, String title) {
        super(parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent), title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        body.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
        status.setForeground(Palette.ERROR);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(body, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout());
        south.add(status, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.EAST);
        south.setBorder(BorderFactory.createEmptyBorder(0, 10, 6, 6));
        getContentPane().add(south, BorderLayout.SOUTH);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /** Adds a component as the next full-width row. */
    void addRow(Component component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = rows++;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(4, 4, 4, 4);
        body.add(component, c);
    }

    JButton addButton(String text) {
        JButton b = new JButton(text);
        buttons.add(b);
        return b;
    }

    /** Shows a message in the status line: red for problems, green when ready. */
    void setStatus(String text, boolean ok) {
        status.setForeground(ok ? Palette.OK : Palette.ERROR);
        status.setText("<html>" + SwingUiDialogs.escape(text) + "</html>");
    }

    void showUntilClosed() {
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
        setVisible(true);
    }
}
