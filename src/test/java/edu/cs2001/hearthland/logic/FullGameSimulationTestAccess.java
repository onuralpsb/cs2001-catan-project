package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.tools.DemoPositions;

import java.util.List;

/** Shared helper for other test packages: a reproducible mid-game position. */
public final class FullGameSimulationTestAccess {

    private FullGameSimulationTestAccess() {
    }

    public static GameState midGame(int players, MetropolisSide side, long seed, int turn) {
        List<String> names = List.of("Ada", "Bora", "Cem", "Deniz").subList(0, players);
        return DemoPositions.play(DemoPositions.setup(names, 1, side, seed), turn, 0, true);
    }
}
