package edu.cs2001.hearthland.app;

import edu.cs2001.hearthland.gui.MainFrame;
import edu.cs2001.hearthland.gui.SwingUiDialogs;
import edu.cs2001.hearthland.persistence.GameFileStore;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/** Application entry point. Creates the GUI on the event-dispatch thread. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            installLookAndFeel();
            new MainFrame(new SwingUiDialogs(), new GameFileStore()).setVisible(true);
        });
    }

    /** Uses the cross-platform Nimbus look and feel so the game looks the same on every OS. */
    public static void installLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException
                 | UnsupportedLookAndFeelException e) {
            System.err.println("Using the default look and feel: " + e.getMessage());
        }
    }
}
