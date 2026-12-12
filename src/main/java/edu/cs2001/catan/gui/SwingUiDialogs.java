package edu.cs2001.catan.gui;

import edu.cs2001.catan.persistence.GameFileStore;

import java.awt.Component;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

/** {@link UiDialogs} implemented with JOptionPane and JFileChooser. */
public final class SwingUiDialogs implements UiDialogs {

    /** Buttons of the result screen, in the order of {@link GameOverChoice}. */
    static final String[] GAME_OVER_OPTIONS = {"Play again (same players)", "New game…", "Close"};

    @Override
    public void info(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void error(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public boolean confirm(Component parent, String title, String message) {
        return JOptionPane.showConfirmDialog(parent, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    @Override
    public SaveChoice askSaveChanges(Component parent, String message) {
        Object[] options = {"Save", "Don't save", "Cancel"};
        int r = JOptionPane.showOptionDialog(parent, message, "Unsaved changes", JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[0]);
        return switch (r) {
            case 0 -> SaveChoice.SAVE;
            case 1 -> SaveChoice.DISCARD;
            default -> SaveChoice.CANCEL;
        };
    }

    @Override
    public GameOverChoice gameOver(Component parent, String standings) {
        Object[] options = GAME_OVER_OPTIONS.clone();
        int r = JOptionPane.showOptionDialog(parent, standings, "Game over", JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE, null, options, options[0]);
        return switch (r) {
            case 0 -> GameOverChoice.PLAY_AGAIN;
            case 1 -> GameOverChoice.NEW_GAME;
            default -> GameOverChoice.CLOSE;
        };
    }

    private static JFileChooser chooser(Path startDirectory) {
        JFileChooser fc = new JFileChooser(Files.isDirectory(startDirectory) ? startDirectory.toFile() : null);
        fc.setFileFilter(new FileNameExtensionFilter("Catan saves (*.json)", GameFileStore.EXTENSION));
        return fc;
    }

    @Override
    public Optional<Path> chooseOpenFile(Component parent, Path startDirectory) {
        JFileChooser fc = chooser(startDirectory);
        fc.setDialogTitle("Open saved game");
        if (fc.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return Optional.empty();
        }
        return Optional.of(fc.getSelectedFile().toPath());
    }

    @Override
    public Optional<Path> chooseSaveFile(Component parent, Path startDirectory, String suggestedName) {
        JFileChooser fc = chooser(startDirectory);
        fc.setDialogTitle("Save game");
        fc.setSelectedFile(new File(fc.getCurrentDirectory(), suggestedName));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return Optional.empty();
        }
        Path p = fc.getSelectedFile().toPath();
        if (!p.getFileName().toString().toLowerCase().endsWith("." + GameFileStore.EXTENSION)) {
            p = p.resolveSibling(p.getFileName() + "." + GameFileStore.EXTENSION);
        }
        if (Files.exists(p) && !confirm(parent, "Replace file?", p.getFileName() + " already exists. Replace it?")) {
            return Optional.empty();
        }
        return Optional.of(p);
    }

    @Override
    public Optional<String> choose(Component parent, String title, String message, List<String> options) {
        Object[] values = options.toArray();
        Object r = JOptionPane.showInputDialog(parent, message, title, JOptionPane.QUESTION_MESSAGE, null, values, values[0]);
        return Optional.ofNullable((String) r);
    }

    @Override
    public void handover(Component parent, String playerName, String reason) {
        JOptionPane.showMessageDialog(parent,
                "<html><h2>Pass the computer to " + escape(playerName) + "</h2>" + escape(reason)
                        + "<br><br>Other players, please look away.<br>Click OK when <b>" + escape(playerName)
                        + "</b> is ready.</html>",
                "Hand over", JOptionPane.PLAIN_MESSAGE);
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
