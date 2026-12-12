package edu.cs2001.hearthland.persistence;

import edu.cs2001.hearthland.logic.FullGameSimulationTestAccess;
import edu.cs2001.hearthland.logic.TestFixtures;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
        state = FullGameSimulationTestAccess.midGame(4, MetropolisSide.B, 2024L, 10);
        json = store.toJson(state);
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
        GameState s = edu.cs2001.hearthland.logic.GameFactory.newGame(new edu.cs2001.hearthland.logic.GameSetup(
                java.util.List.of(new edu.cs2001.hearthland.logic.PlayerSpec("Çağrı \"Ç\"", edu.cs2001.hearthland.model.PlayerKind.HUMAN),
                        new edu.cs2001.hearthland.logic.PlayerSpec("Onur 🎲", edu.cs2001.hearthland.model.PlayerKind.COMPUTER),
                        new edu.cs2001.hearthland.logic.PlayerSpec("Ünal\\Öz", edu.cs2001.hearthland.model.PlayerKind.COMPUTER)),
                MetropolisSide.A, false, 1L), new java.util.Random(1));
        Path file = dir.resolve("ünicode.json");
        store.save(file, s);
        assertEquals("Çağrı \"Ç\"", store.load(file).getPlayers().get(0).getName());
        assertEquals("Ünal\\Öz", store.load(file).getPlayers().get(2).getName());
    }

    @Test
    void utf8ByteOrderMarkIsAccepted() throws Exception {
        Path file = dir.resolve("bom.json");
        Files.writeString(file, "\uFEFF" + json, StandardCharsets.UTF_8);
        assertEquals(TestFixtures.snapshot(state), TestFixtures.snapshot(store.load(file)));
    }

    @Test
    void missingEmptyAndNonUtf8FilesAreReported() throws IOException {
        SaveFormatException missing = assertThrows(SaveFormatException.class, () -> store.load(dir.resolve("nope.json")));
        assertTrue(missing.getMessage().contains("does not exist"));
        Path empty = Files.createFile(dir.resolve("empty.json"));
        assertTrue(assertThrows(SaveFormatException.class, () -> store.load(empty)).getMessage().contains("empty"));
        Path binary = Files.write(dir.resolve("bin.json"), new byte[]{(byte) 0xC3, (byte) 0x28, 0x7B});
        assertTrue(assertThrows(SaveFormatException.class, () -> store.load(binary)).getMessage().contains("UTF-8"));
    }

    private SaveFormatException loadModified(UnaryOperator<String> change) throws IOException {
        Path f = dir.resolve("modified.json");
        Files.writeString(f, change.apply(json), StandardCharsets.UTF_8);
        return assertThrows(SaveFormatException.class, () -> store.load(f));
    }

    @Test
    void malformedAndInconsistentSavesAreRejected() throws IOException {
        assertTrue(loadModified(j -> j.substring(0, j.length() / 2)).getMessage().contains("Malformed JSON"));
        assertTrue(loadModified(j -> j.replace("\"version\": 1", "\"version\": 2"))
                .getMessage().contains("Unsupported save file version 2"));
        assertTrue(loadModified(j -> j.replace("hearthland-save", "other-game"))
                .getMessage().contains("not a Hearthland save"));
        // duplicate card: the first resource of the deck appears twice
        String firstDeckCard = state.getResourceDeck().peek().getId();
        assertTrue(loadModified(j -> j.replaceFirst("\"resourceDeck\": \\[", "\"resourceDeck\": [\"" + firstDeckCard + "\", "))
                .getMessage().contains("more than once"));
        // missing card
        assertTrue(loadModified(j -> j.replace("\"" + firstDeckCard + "\", ", "").replace(", \"" + firstDeckCard + "\"", ""))
                .getMessage().contains("missing cards"));
        assertTrue(loadModified(j -> j.replace("\"" + firstDeckCard + "\"", "\"R-GOLD-01\""))
                .getMessage().contains("Unknown card id"));
        assertTrue(loadModified(j -> j.replace("\"phase\": \"", "\"phase\": \"X"))
                .getMessage().contains("Unsupported value"));
        assertTrue(loadModified(j -> j.replace("\"activePlayer\": \"P", "\"activePlayer\": \"Q"))
                .getMessage().contains("Unknown player"));
        assertTrue(loadModified(j -> j.replaceFirst("\"number\": \\d+", "\"number\": -3"))
                .getMessage().contains("out of range"));
        assertTrue(loadModified(j -> j.replaceFirst("\"tradeUsed\": (true|false)", "\"tradeUsed\": \"yes\""))
                .getMessage().contains("true/false"));
    }

    @Test
    void inconsistentAwardIsRejected() throws IOException {
        String fresh = store.toJson(TestFixtures.newState(3, MetropolisSide.A, 5));
        assertTrue(fresh.contains("\"LONGEST_ROAD\": null"));
        Path f = dir.resolve("award.json");
        Files.writeString(f, fresh.replace("\"LONGEST_ROAD\": null", "\"LONGEST_ROAD\": \"P1\""));
        SaveFormatException e = assertThrows(SaveFormatException.class, () -> store.load(f));
        assertTrue(e.getMessage().contains("holds Longest Road without 3 roads"), e.getMessage());
    }

    @Test
    void illegalBuildingStackIsRejected() throws IOException {
        GameState s = TestFixtures.newState(3, MetropolisSide.A, 6);
        String metro = s.getMetropolisSupply().get(0).getId();
        String site = s.getPlayers().get(0).getTableau().getSites().get(0).getId();
        String text = store.toJson(s)
                .replace("\"metropolisSupply\": [\"" + metro + "\", ", "\"metropolisSupply\": [")
                .replace("[\"" + site + "\"]", "[\"" + site + "\", \"" + metro + "\"]");
        Path f = dir.resolve("stack.json");
        Files.writeString(f, text);
        SaveFormatException e = assertThrows(SaveFormatException.class, () -> store.load(f));
        assertTrue(e.getMessage().contains("cannot be in"), e.getMessage());
    }

    @Test
    void failedSaveKeepsThePreviousFile() throws Exception {
        Path file = dir.resolve("keep.json");
        store.save(file, state);
        String original = Files.readString(file);
        Path notADirectory = Files.writeString(dir.resolve("plain-file"), "x");
        assertThrows(IOException.class, () -> store.save(notADirectory.resolve("game.json"), state));
        dir.toFile().setWritable(false);
        try {
            assertThrows(IOException.class, () -> store.writeJson(file, "{\"incomplete\""));
        } finally {
            dir.toFile().setWritable(true);
        }
        assertEquals(original, Files.readString(file), "the last valid save is untouched");
        store.load(file);
    }
}
