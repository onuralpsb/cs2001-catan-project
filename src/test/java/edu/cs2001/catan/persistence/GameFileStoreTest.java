package edu.cs2001.catan.persistence;

import edu.cs2001.catan.logic.GameFactory;
import edu.cs2001.catan.logic.GameSetup;
import edu.cs2001.catan.logic.MapLayout;
import edu.cs2001.catan.logic.PlayerSpec;
import edu.cs2001.catan.logic.TestFixtures;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Award;
import edu.cs2001.catan.model.PlayerKind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameFileStoreTest {

    @TempDir
    Path dir;
    private final GameFileStore store = new GameFileStore();
    private GameState state;
    private String json;

    @BeforeEach
    void setUp() {
        state = TestFixtures.midGame(4, 2024L, 300);
        json = store.toJson(state);
    }

    @Test
    void missingEarnedAwardCannotLowerTheScore() throws Exception {
        GameState game = TestFixtures.midGame(4, 2027L, 180);
        var leader = game.getAwardHolder(Award.LARGEST_ARMY).orElseThrow();
        Path file = dir.resolve("army.json");
        store.save(file, game);
        int points = game.getTotalVictoryPoints(leader);
        game.setAwardHolder(Award.LARGEST_ARMY, null);
        assertRejected(game, "Largest Army");
        assertThrows(IOException.class, () -> store.save(file, game));
        GameState restored = store.load(file);
        assertEquals(points, restored.getTotalVictoryPoints(restored.getPlayer(leader.getId())));
    }

    @Test
    void setupRejectsRolledDice() throws Exception {
        GameState game = TestFixtures.newGame(4, 2026L);
        game.setDice(6, 6);
        assertRejected(game, "dice");
    }

    @Test
    void setupRejectsDevelopmentCardEffects() throws Exception {
        GameState game = TestFixtures.newGame(3, 2026L);
        game.setDevelopmentCardPlayed(true);
        game.setFreeRoads(2);
        assertRejected(game, "development card");
        game.setFreeRoads(0);
        assertRejected(game, "development card");
    }

    private void assertRejected(GameState game, String reason) throws IOException {
        Path file = Files.writeString(dir.resolve("invalid.json"), store.toJson(game));
        var error = assertThrows(SaveFormatException.class, () -> store.load(file));
        assertTrue(error.getMessage().contains(reason), error.getMessage());
    }

    @Test
    void invalidTimestampCannotReplaceAValidSave() throws Exception {
        Path file = dir.resolve("dated.json");
        store.save(file, state);
        String original = Files.readString(file);
        String invalid = original.replaceFirst("\"savedAt\": \"[^\"]+\"", "\"savedAt\": \"yesterday\"");
        assertThrows(IOException.class, () -> store.writeJson(file, invalid));
        assertEquals(original, Files.readString(file));
        Path bad = Files.writeString(dir.resolve("bad-date.json"), invalid);
        assertTrue(assertThrows(SaveFormatException.class, () -> store.load(bad)).getMessage().contains("savedAt"));
    }

    @Test
    void saveAndLoadRestoresTheCompleteGame() throws Exception {
        Path file = dir.resolve("game.json");
        store.save(file, state);
        GameState loaded = store.load(file);
        assertEquals(TestFixtures.snapshot(state), TestFixtures.snapshot(loaded));
        try (var files = Files.list(dir)) {
            assertEquals(1, files.count(), "no temporary file is left behind");
        }
    }

    @Test
    void unicodeNamesSurviveSaving() throws Exception {
        GameState s = GameFactory.newGame(new GameSetup(List.of(
                new PlayerSpec("Zoë \"Z\"", PlayerKind.HUMAN),
                new PlayerSpec("Kai 🎲", PlayerKind.COMPUTER),
                new PlayerSpec("Ana\\Lund", PlayerKind.COMPUTER)), MapLayout.RANDOM, 1L), new Random(1));
        Path file = dir.resolve("unicode-é.json");
        store.save(file, s);
        GameState loaded = store.load(file);
        assertEquals("Zoë \"Z\"", loaded.getPlayers().get(0).getName());
        assertEquals("Kai 🎲", loaded.getPlayers().get(1).getName());
        assertEquals("Ana\\Lund", loaded.getPlayers().get(2).getName());
        assertEquals(TestFixtures.snapshot(s), TestFixtures.snapshot(loaded));
    }

    @Test
    void utf8ByteOrderMarkIsAccepted() throws Exception {
        Path file = dir.resolve("bom.json");
        Files.writeString(file, "﻿" + json, StandardCharsets.UTF_8);
        assertEquals(TestFixtures.snapshot(state), TestFixtures.snapshot(store.load(file)));
    }

    @Test
    void missingEmptyAndNonUtf8FilesAreReported() throws IOException {
        assertTrue(assertThrows(SaveFormatException.class, () -> store.load(dir.resolve("nope.json"))).getMessage().contains("does not exist"));
        Path empty = Files.createFile(dir.resolve("empty.json"));
        assertTrue(assertThrows(SaveFormatException.class, () -> store.load(empty)).getMessage().contains("empty"));
        Path binary = Files.write(dir.resolve("bin.json"), new byte[]{(byte) 0xC3, (byte) 0x28, 0x7B});
        assertTrue(assertThrows(SaveFormatException.class, () -> store.load(binary)).getMessage().contains("UTF-8"));
    }

    private String loadModified(UnaryOperator<String> change) throws IOException {
        Path f = dir.resolve("modified.json");
        String changed = change.apply(json);
        assertTrue(!changed.equals(json), "the change must alter the file");
        Files.writeString(f, changed, StandardCharsets.UTF_8);
        return assertThrows(SaveFormatException.class, () -> store.load(f)).getMessage();
    }

    @Test
    void malformedAndUnsupportedSavesAreRejected() throws IOException {
        assertTrue(loadModified(j -> j.substring(0, j.length() / 2)).contains("Malformed JSON"));
        assertTrue(loadModified(j -> j.replace("\"version\": 1", "\"version\": 2")).contains("Unsupported save file version 2"));
        assertTrue(loadModified(j -> j.replace("catan-save", "other-game")).contains("not a Catan save"));
        assertTrue(loadModified(j -> j.replaceFirst("\"phase\": \"", "\"phase\": \"X")).contains("Unsupported value"));
        assertTrue(loadModified(j -> j.replaceFirst("\"owner\": \"P", "\"owner\": \"Q")).contains("Unknown player"));
        assertTrue(loadModified(j -> j.replaceFirst("\"robber\": \\d+", "\"robber\": 99")).contains("out of range"));
        assertTrue(loadModified(j -> j.replaceFirst("\"developmentCardPlayed\": (true|false)", "\"developmentCardPlayed\": \"yes\""))
                .contains("true or false"));
    }

    @Test
    void duplicateAndMissingDevelopmentCardsAreRejected() throws IOException {
        String top = state.getDevelopmentDeck().get(0).getId();
        assertTrue(loadModified(j -> j.replaceFirst("\"developmentDeck\": \\[", "\"developmentDeck\": [\"" + top + "\", "))
                .contains("more than once"));
        assertTrue(loadModified(j -> j.replace("\"" + top + "\", ", "").replace(", \"" + top + "\"", ""))
                .contains("missing development cards"));
        assertTrue(loadModified(j -> j.replace("\"" + top + "\"", "\"XX-01\"")).contains("Unknown development card id"));
    }

    @Test
    void aSaveThatBreaksTheRulesIsRejected() throws IOException {
        GameState fresh = TestFixtures.midGame(3, 5L, 12);
        String text = store.toJson(fresh);
        assertTrue(text.contains("\"LONGEST_ROAD\": null"));
        Path f = dir.resolve("award.json");
        Files.writeString(f, text.replace("\"LONGEST_ROAD\": null", "\"LONGEST_ROAD\": \"P1\""));
        String msg = assertThrows(SaveFormatException.class, () -> store.load(f)).getMessage();
        assertTrue(msg.startsWith("The saved game is inconsistent"), msg);
    }

    @Test
    void failedSaveKeepsThePreviousFile() throws Exception {
        Path file = dir.resolve("keep.json");
        store.save(file, state);
        String original = Files.readString(file);
        Path notADirectory = Files.writeString(dir.resolve("plain-file"), "x");
        assertThrows(IOException.class, () -> store.save(notADirectory.resolve("game.json"), state));
        assertThrows(IOException.class, () -> store.writeJson(file, "{\"incomplete\""));
        assertEquals(original, Files.readString(file), "the last valid save is untouched");
        store.load(file);
    }
}
