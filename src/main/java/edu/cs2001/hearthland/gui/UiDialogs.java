package edu.cs2001.hearthland.gui;

import java.awt.Component;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Standard user prompts used by the main window. The Swing implementation shows real dialogs;
 * automated GUI tests use a scripted implementation so workflows can run without clicks.
 */
public interface UiDialogs {

    /** Answer to "save changes?". */
    enum SaveChoice { SAVE, DISCARD, CANCEL }

    /** Answer on the result screen at the end of a game. */
    enum GameOverChoice { PLAY_AGAIN, NEW_GAME, CLOSE }

    void info(Component parent, String title, String message);

    void error(Component parent, String title, String message);

    boolean confirm(Component parent, String title, String message);

    SaveChoice askSaveChanges(Component parent, String message);

    Optional<Path> chooseOpenFile(Component parent, Path startDirectory);

    Optional<Path> chooseSaveFile(Component parent, Path startDirectory, String suggestedName);

    /** Shows the result screen (winner and final standings) and asks what to do next. */
    GameOverChoice gameOver(Component parent, String standings);

    /** Tells the players to pass the computer to someone (hot-seat privacy). */
    void handover(Component parent, String playerName, String reason);
}
