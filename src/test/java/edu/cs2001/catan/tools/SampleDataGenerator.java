package edu.cs2001.catan.tools;

import edu.cs2001.catan.logic.TestFixtures;
import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.logic.GameFactory;
import edu.cs2001.catan.logic.GameSetup;
import edu.cs2001.catan.logic.MapLayout;
import edu.cs2001.catan.logic.PlayerSpec;
import edu.cs2001.catan.logic.ai.ComputerAgent;
import edu.cs2001.catan.logic.ai.ComputerTurnPlanner;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.PlayerKind;
import edu.cs2001.catan.persistence.GameFileStore;
import edu.cs2001.catan.persistence.SaveFormatException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

/** Regenerates the checked-in example saves for the current board-game save format. */
public final class SampleDataGenerator {

    private SampleDataGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Path directory = Path.of(args.length == 0 ? "sample-data" : args[0]);
        Path malformed = Files.createDirectories(directory.resolve("malformed"));
        GameFileStore store = new GameFileStore();

        write(store, directory.resolve("01-new-game.json"), TestFixtures.newGame(4, 2026L));
        write(store, directory.resolve("02-midgame.json"), TestFixtures.midGame(4, 2027L, 180));
        write(store, directory.resolve("03-three-player.json"), TestFixtures.midGame(3, 2028L, 120));
        write(store, directory.resolve("04-random-map.json"), randomMapGame(2029L));

        String valid = Files.readString(directory.resolve("02-midgame.json"), StandardCharsets.UTF_8);
        Files.writeString(malformed.resolve("truncated.json"), valid.substring(0, valid.length() / 2));
        Files.writeString(malformed.resolve("wrong-format.json"), valid.replace("catan-save", "other-save"));
        Files.writeString(malformed.resolve("unsupported-version.json"), valid.replace("\"version\": 1", "\"version\": 2"));
        Files.writeString(malformed.resolve("unknown-player.json"), valid.replaceFirst("\"active\": \"P[1-4]\"", "\"active\": \"P9\""));
        Files.writeString(malformed.resolve("empty.json"), "");
        Files.write(malformed.resolve("not-utf8.json"), new byte[]{(byte) 0xC3, (byte) 0x28, 0x7B});

        for (String name : List.of("01-new-game", "02-midgame", "03-three-player", "04-random-map")) {
            store.load(directory.resolve(name + ".json"));
        }
        for (String name : List.of("truncated", "wrong-format", "unsupported-version", "unknown-player", "empty", "not-utf8")) {
            try {
                store.load(malformed.resolve(name + ".json"));
                throw new IllegalStateException("Invalid sample unexpectedly loaded: " + name);
            } catch (SaveFormatException expected) {
                // A malformed fixture must exercise the application's error path.
            }
        }
        System.out.println("Generated current Catan sample saves in " + directory.toAbsolutePath());
    }

    private static void write(GameFileStore store, Path path, GameState state) throws Exception {
        store.save(path, state);
    }

    private static GameState randomMapGame(long seed) {
        GameSetup setup = new GameSetup(List.of(
                new PlayerSpec("Ada", PlayerKind.HUMAN),
                new PlayerSpec("Ben", PlayerKind.COMPUTER),
                new PlayerSpec("Cleo", PlayerKind.COMPUTER),
                new PlayerSpec("Dev", PlayerKind.COMPUTER)), MapLayout.RANDOM, seed);
        GameState state = GameFactory.newGame(setup, new Random(seed));
        GameEngine engine = new GameEngine(state, new Random(seed), p -> new ComputerAgent());
        ComputerTurnPlanner planner = new ComputerTurnPlanner();
        try {
            for (int i = 0; i < 100 && !state.isGameOver(); i++) {
                planner.step(engine);
            }
        } catch (GameRuleException e) {
            throw new IllegalStateException("The seeded sample game violated a rule", e);
        }
        return state;
    }
}
