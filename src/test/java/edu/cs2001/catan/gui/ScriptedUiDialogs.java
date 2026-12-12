package edu.cs2001.catan.gui;

import java.awt.Component;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/** Test implementation of {@link UiDialogs}: records every message and returns scripted answers. */
final class ScriptedUiDialogs implements UiDialogs {

    final List<String> infos = new ArrayList<>();
    final List<String> errors = new ArrayList<>();
    final List<String> handovers = new ArrayList<>();
    final Deque<Boolean> confirmAnswers = new ArrayDeque<>();
    final Deque<SaveChoice> saveAnswers = new ArrayDeque<>();
    final List<String> results = new ArrayList<>();
    final Deque<GameOverChoice> gameOverAnswers = new ArrayDeque<>();
    final Deque<String> chooseAnswers = new ArrayDeque<>();
    final List<String> chooseQuestions = new ArrayList<>();
    Path openAnswer;
    Path saveAnswer;

    @Override
    public void info(Component parent, String title, String message) {
        infos.add(title + ": " + message);
    }

    @Override
    public void error(Component parent, String title, String message) {
        errors.add(title + ": " + message);
    }

    @Override
    public boolean confirm(Component parent, String title, String message) {
        return confirmAnswers.isEmpty() ? false : confirmAnswers.poll();
    }

    @Override
    public SaveChoice askSaveChanges(Component parent, String message) {
        return saveAnswers.isEmpty() ? SaveChoice.CANCEL : saveAnswers.poll();
    }

    @Override
    public Optional<Path> chooseOpenFile(Component parent, Path startDirectory) {
        return Optional.ofNullable(openAnswer);
    }

    @Override
    public Optional<Path> chooseSaveFile(Component parent, Path startDirectory, String suggestedName) {
        return Optional.ofNullable(saveAnswer);
    }

    @Override
    public GameOverChoice gameOver(Component parent, String standings) {
        results.add(standings);
        return gameOverAnswers.isEmpty() ? GameOverChoice.CLOSE : gameOverAnswers.poll();
    }

    /** Returns the next scripted answer, or the first option if none is scripted. */
    @Override
    public Optional<String> choose(Component parent, String title, String message, List<String> options) {
        chooseQuestions.add(title + ": " + message);
        return Optional.of(chooseAnswers.isEmpty() ? options.get(0) : chooseAnswers.poll());
    }

    @Override
    public void handover(Component parent, String playerName, String reason) {
        handovers.add(playerName);
    }
}
