package edu.cs2001.catan.logic;

import edu.cs2001.catan.logic.ai.ComputerAgent;
import edu.cs2001.catan.logic.ai.ComputerTurnPlanner;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerKind;
import edu.cs2001.catan.persistence.GameStateCodec;
import edu.cs2001.catan.persistence.Json;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plays whole games between computer players. After every single action the state must pass
 * the save-file validator, and every 50 actions it must survive a save/load round trip.
 */
class FullGameSimulationTest {

    private static final int MAX_STEPS = 20_000;

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20})
    void computerPlayersFinishAGameWithinTheRules(long seed) throws Exception {
        int players = seed % 2 == 0 ? 4 : 3;
        List<PlayerSpec> specs = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            specs.add(new PlayerSpec(TestFixtures.NAMES.get(i), i == 0 ? PlayerKind.HUMAN : PlayerKind.COMPUTER));
        }
        MapLayout layout = seed % 3 == 0 ? MapLayout.STANDARD : MapLayout.RANDOM;
        GameState s = GameFactory.newGame(new GameSetup(specs, layout, seed), new Random(seed));
        ComputerAgent agent = new ComputerAgent();
        GameEngine e = new GameEngine(s, new Random(seed), p -> agent);
        ComputerTurnPlanner planner = new ComputerTurnPlanner();
        int steps = 0;
        while (!s.isGameOver()) {
            planner.step(e);
            steps++;
            List<String> problems = StateValidator.validate(s);
            assertTrue(problems.isEmpty(), "seed " + seed + " step " + steps + ": " + problems);
            if (steps % 50 == 0) {
                GameState copy = GameStateCodec.decode(Json.parse(Json.write(GameStateCodec.encode(s))));
                assertEquals(TestFixtures.snapshot(s), TestFixtures.snapshot(copy));
            }
            assertTrue(steps < MAX_STEPS, "seed " + seed + ": the game does not end");
        }
        Player winner = s.getWinner().orElseThrow();
        assertTrue(s.getTotalVictoryPoints(winner) >= GameState.WINNING_POINTS);
        assertEquals(winner, s.getActivePlayer(), "a player wins on their own turn");
    }
}
