package edu.cs2001.hearthland.tools;

import edu.cs2001.hearthland.logic.BuildRequest;
import edu.cs2001.hearthland.logic.GameEngine;
import edu.cs2001.hearthland.logic.GameFactory;
import edu.cs2001.hearthland.logic.GameSetup;
import edu.cs2001.hearthland.logic.PlayerSpec;
import edu.cs2001.hearthland.logic.ai.ComputerAgent;
import edu.cs2001.hearthland.logic.ai.ComputerTurnPlanner;
import edu.cs2001.hearthland.model.GameRuleException;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.PlayerKind;
import edu.cs2001.hearthland.model.TurnPhase;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/** Reproducible demonstration positions produced by letting computer logic play. */
public final class DemoPositions {

    private DemoPositions() {
    }

    public static GameSetup setup(List<String> names, int humans, MetropolisSide side, long seed) {
        List<PlayerSpec> specs = new java.util.ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            specs.add(new PlayerSpec(names.get(i), i < humans ? PlayerKind.HUMAN : PlayerKind.COMPUTER));
        }
        return new GameSetup(specs, side, true, seed);
    }

    /**
     * Plays automatically (every seat uses the computer logic) until at least {@code minTurn} and
     * seat {@code seat} is active, then stops at the start of that seat's action phase.
     * Positions where somebody already has 6+ points are skipped so the demo is not over.
     */
    /** Plays a computer-only game from the setup until somebody wins. */
    public static GameState playToEnd(GameSetup setup) {
        GameState state = GameFactory.newGame(setup, new Random(setup.seed()));
        GameEngine engine = new GameEngine(state, new Random(setup.seed() + 1), p -> new ComputerAgent());
        ComputerTurnPlanner planner = new ComputerTurnPlanner();
        try {
            while (!state.isGameOver()) {
                engine.produceResources();
                Optional<BuildRequest> next;
                while (!state.isGameOver() && (next = planner.chooseBuild(engine)).isPresent()) {
                    engine.build(next.get());
                }
                if (!state.isGameOver()) {
                    engine.endTurn();
                }
            }
            return state;
        } catch (GameRuleException e) {
            throw new IllegalStateException(e);
        }
    }

    public static GameState play(GameSetup setup, int minTurn, int seat, boolean produce) {
        GameState state = GameFactory.newGame(setup, new Random(setup.seed()));
        GameEngine engine = new GameEngine(state, new Random(setup.seed() + 1), p -> new ComputerAgent());
        ComputerTurnPlanner planner = new ComputerTurnPlanner();
        try {
            while (true) {
                if (state.isGameOver()) {
                    throw new IllegalStateException("Game ended before the requested position; try another seed");
                }
                if (state.getTurnNumber() >= minTurn && state.getActiveIndex() == seat
                        && state.getPhase() == TurnPhase.PRODUCTION) {
                    if (produce) {
                        engine.produceResources();
                    }
                    return state;
                }
                engine.produceResources();
                Optional<BuildRequest> next;
                while (!state.isGameOver() && (next = planner.chooseBuild(engine)).isPresent()) {
                    engine.build(next.get());
                }
                if (!state.isGameOver()) {
                    engine.endTurn();
                }
            }
        } catch (GameRuleException e) {
            throw new IllegalStateException(e);
        }
    }
}
