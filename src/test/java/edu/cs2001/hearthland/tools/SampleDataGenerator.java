package edu.cs2001.hearthland.tools;

import edu.cs2001.hearthland.logic.AwardResolver;
import edu.cs2001.hearthland.logic.GameFactory;
import edu.cs2001.hearthland.logic.StateValidator;
import edu.cs2001.hearthland.logic.TestFixtures;
import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.EventCard;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.model.TurnPhase;
import edu.cs2001.hearthland.persistence.GameFileStore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

/**
 * Developer tool (not a test): regenerates the fictional demonstration files in
 * {@code sample-data/}. All valid files are produced by the real engine/codec and checked
 * with {@link StateValidator}; the malformed files are derived from a valid one.
 */
public final class SampleDataGenerator {

    private static final List<String> NAMES = List.of("Onur", "Çağrı", "Bot Ayla", "Bot Kerem");
    private static final GameFileStore STORE = new GameFileStore();

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args.length > 0 ? args[0] : "sample-data");
        Path bad = out.resolve("malformed");
        Files.createDirectories(bad);

        GameState fresh = GameFactory.newGame(DemoPositions.setup(NAMES, 1, MetropolisSide.A, 1001L), new Random(1001L));
        write(out.resolve("01-new-game-4p-sideA.json"), fresh);

        write(out.resolve("02-midgame-4p-sideA.json"),
                DemoPositions.play(DemoPositions.setup(NAMES, 2, MetropolisSide.A, 2026L), 14, 0, true));

        write(out.resolve("03-hotseat-3p-sideB.json"),
                DemoPositions.play(DemoPositions.setup(List.of("Onur", "Çağrı", "Bot Ayla"), 2, MetropolisSide.B, 77L),
                        5, 1, false));

        write(out.resolve("04-near-victory.json"), nearVictory());
        write(out.resolve("05-robber-demo.json"), robberDemo());

        String valid = Files.readString(out.resolve("01-new-game-4p-sideA.json"), StandardCharsets.UTF_8);
        String firstDeck = fresh.getResourceDeck().peek().getId();
        Files.writeString(bad.resolve("truncated.json"), valid.substring(0, valid.length() / 3));
        Files.writeString(bad.resolve("unsupported-version.json"), valid.replace("\"version\": 1", "\"version\": 7"));
        Files.writeString(bad.resolve("wrong-format.json"), valid.replace("hearthland-save", "spreadsheet"));
        Files.writeString(bad.resolve("duplicate-card.json"),
                valid.replaceFirst("\"resourceDeck\": \\[", "\"resourceDeck\": [\"" + firstDeck + "\", "));
        Files.writeString(bad.resolve("missing-card.json"), valid.replace("\"" + firstDeck + "\", ", ""));
        Files.writeString(bad.resolve("unknown-player.json"),
                valid.replace("\"activePlayer\": \"P", "\"activePlayer\": \"X"));
        Files.writeString(bad.resolve("empty.json"), "");
        Files.write(bad.resolve("not-utf8.json"), new byte[]{(byte) 0xFF, (byte) 0xFE, 0x7B, 0x7D});

        for (Path p : Files.list(bad).sorted().toList()) {
            try {
                STORE.load(p);
                throw new IllegalStateException(p + " unexpectedly loaded");
            } catch (edu.cs2001.hearthland.persistence.SaveFormatException expected) {
                System.out.println(p.getFileName() + " -> " + expected.getMessage());
            }
        }
        System.out.println("Sample data written to " + out.toAbsolutePath());
    }

    private static void write(Path file, GameState s) throws Exception {
        List<String> problems = StateValidator.validate(s);
        if (!problems.isEmpty()) {
            throw new IllegalStateException(file + ": " + problems);
        }
        STORE.save(file, s);
        STORE.load(file); // round-trip check
        System.out.println("wrote " + file.getFileName());
    }

    /** Onur (human) has 6 VP, is in the action phase and can pay for the Settlement in the market. */
    private static GameState nearVictory() {
        GameState s = GameFactory.newGame(DemoPositions.setup(NAMES, 1, MetropolisSide.A, 404L), new Random(404L));
        TestFixtures.startActionPhaseWithEmptyHands(s);
        Player onur = s.getPlayers().get(0);
        TestFixtures.placeDirect(s, onur, BuildingType.CITY);
        TestFixtures.placeDirect(s, onur, BuildingType.SETTLEMENT);
        TestFixtures.placeDirect(s, onur, BuildingType.SETTLEMENT);
        TestFixtures.placeDirect(s, onur, BuildingType.ROAD);
        TestFixtures.placeDirect(s, onur, BuildingType.ROAD);
        s.setAwardHolder(Award.LONGEST_ROAD, AwardResolver.determineHolder(s, Award.LONGEST_ROAD).orElse(null));
        Player ayla = s.getPlayers().get(2);
        TestFixtures.placeDirect(s, ayla, BuildingType.SETTLEMENT);
        TestFixtures.placeDirect(s, ayla, BuildingType.KNIGHT);
        TestFixtures.give(s, ayla, ResourceBundle.of(ResourceType.ORE, 2, ResourceType.WOOL, 1));
        TestFixtures.give(s, s.getPlayers().get(1), ResourceBundle.of(ResourceType.GRAIN, 3));
        TestFixtures.give(s, s.getPlayers().get(3), ResourceBundle.of(ResourceType.BRICK, 2));
        TestFixtures.give(s, onur, BuildingType.SETTLEMENT.getCost().plus(ResourceBundle.of(ResourceType.ORE, 1)));
        TestFixtures.ensureInMarket(s, BuildingType.SETTLEMENT);
        s.setTurnNumber(17);
        s.addLog("Demonstration position: Onur needs one more point. Build the Settlement to win.");
        return s;
    }

    /** The next event is a Robber; several players hold more than 7 cards. */
    private static GameState robberDemo() {
        GameState s = GameFactory.newGame(DemoPositions.setup(NAMES, 2, MetropolisSide.A, 505L), new Random(505L));
        TestFixtures.startActionPhaseWithEmptyHands(s);
        Player onur = s.getPlayers().get(0);
        Player cagri = s.getPlayers().get(1);
        Player ayla = s.getPlayers().get(2);
        TestFixtures.give(s, onur, BuildingType.SETTLEMENT.getCost().plus(ResourceBundle.of(ResourceType.ORE, 5)));
        TestFixtures.give(s, cagri, ResourceBundle.of(ResourceType.WOOL, 5, ResourceType.GRAIN, 4, ResourceType.ORE, 1));
        TestFixtures.placeDirect(s, ayla, BuildingType.KNIGHT);
        TestFixtures.placeDirect(s, ayla, BuildingType.KNIGHT);
        s.setAwardHolder(Award.LARGEST_ARMY, ayla);
        TestFixtures.give(s, ayla, ResourceBundle.of(ResourceType.BRICK, 4, ResourceType.WOOD, 5));
        TestFixtures.give(s, s.getPlayers().get(3), ResourceBundle.of(ResourceType.WOOD, 3));
        EventCard robber = s.getEventDeck().getCards().stream()
                .filter(e -> e.getName().equals("Robber")).findFirst().orElseThrow();
        s.getEventDeck().removeById(robber.getId());
        s.getEventDeck().addOnTop(robber);
        TestFixtures.ensureInMarket(s, BuildingType.SETTLEMENT);
        s.setPhase(TurnPhase.ACTION);
        s.setTurnNumber(9);
        s.addLog("Demonstration position: the next event card is a Robber. Build the Settlement.");
        return s;
    }
}
