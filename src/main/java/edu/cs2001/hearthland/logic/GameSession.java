package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerAgent;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.function.Function;

/**
 * The game currently open in the application: its engine, the file it was loaded from or
 * saved to, and whether it has unsaved changes.
 */
public final class GameSession {

    private final GameEngine engine;
    private Path file;
    private boolean dirty;

    public GameSession(GameState state, Random random, Function<Player, PlayerAgent> agents, Path file) {
        this.engine = new GameEngine(Objects.requireNonNull(state), random, agents);
        this.file = file;
        this.engine.addListener(s -> dirty = true);
    }

    public GameEngine getEngine() {
        return engine;
    }

    public GameState getState() {
        return engine.getState();
    }

    public Optional<Path> getFile() {
        return Optional.ofNullable(file);
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markDirty() {
        dirty = true;
    }

    /** Called after a successful save. */
    public void markSaved(Path savedTo) {
        this.file = Objects.requireNonNull(savedTo);
        this.dirty = false;
    }
}
