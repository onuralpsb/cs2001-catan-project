package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.logic.ai.ComputerTurnPlanner;
import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Repeated-operation test: plays complete games between computer players with many seeds
 * and checks all invariants after every single action.
 */
class FullGameSimulationTest {

    private static final int MAX_TURNS = 400;

    static int playToEnd(GameState state, long seed) throws GameRuleException {
        GameEngine engine = TestFixtures.engine(state);
        ComputerTurnPlanner planner = new ComputerTurnPlanner();
        while (!state.isGameOver()) {
            if (state.getTurnNumber() > MAX_TURNS) {
                fail("Game with seed " + seed + " did not finish in " + MAX_TURNS + " turns");
            }
            engine.produceResources();
            assertValid(state, seed);
            Optional<BuildRequest> next;
            while (!state.isGameOver() && (next = planner.chooseBuild(engine)).isPresent()) {
                engine.build(next.get());
                assertValid(state, seed);
            }
            if (!state.isGameOver()) {
                engine.endTurn();
                assertValid(state, seed);
            }
        }
        return state.getTurnNumber();
    }

    private static void assertValid(GameState state, long seed) {
        List<String> problems = StateValidator.validate(state);
        assertTrue(problems.isEmpty(), "seed " + seed + ": " + problems);
    }

    @Test
    void manyComputerGamesFinishWithAWinnerAndKeepAllInvariants() throws GameRuleException {
        for (long seed = 1; seed <= 60; seed++) {
            int players = seed % 2 == 0 ? 3 : 4;
            MetropolisSide side = seed % 3 == 0 ? MetropolisSide.B : MetropolisSide.A;
            GameState state = TestFixtures.newState(players, side, seed);
            playToEnd(state, seed);
            Player winner = state.getWinner().orElseThrow();
            assertTrue(state.getVictoryPoints(winner) >= GameState.WINNING_POINTS);
            assertEquals(winner, state.getActivePlayer(), "only the active player can win");
        }
    }
}
