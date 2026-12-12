package edu.cs2001.catan.logic;

import edu.cs2001.catan.logic.ai.ComputerAgent;
import edu.cs2001.catan.logic.ai.ComputerTurnPlanner;
import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.PlayerKind;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.TurnPhase;
import edu.cs2001.catan.model.Vertex;
import edu.cs2001.catan.persistence.GameStateCodec;
import edu.cs2001.catan.persistence.Json;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Builders for game states used by the tests. All names are fictional. */
public final class TestFixtures {

    public static final List<String> NAMES = List.of("Ada", "Ben", "Cleo", "Dev");

    private TestFixtures() {
    }

    /** A new game on the standard map in setup step 0; seat 1 is human, the rest computers. */
    public static GameState newGame(int players, long seed) {
        List<PlayerSpec> specs = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            specs.add(new PlayerSpec(NAMES.get(i), i == 0 ? PlayerKind.HUMAN : PlayerKind.COMPUTER));
        }
        return GameFactory.newGame(new GameSetup(specs, MapLayout.STANDARD, seed), new Random(seed));
    }

    public static GameEngine engine(GameState state, ScriptedAgent agent) {
        return new GameEngine(state, new Random(7), p -> agent);
    }

    /**
     * Skips the setup rounds without placing anything: turn 1, seat 1 active, trade-and-build
     * phase with a roll of 3 + 4 on the dice (so tests can build at once). Tests place pieces
     * themselves with {@link #put}.
     */
    public static void startActionPhase(GameState s) {
        s.setSetupStep(2 * s.getPlayers().size());
        s.setSetupAnchorVertex(-1);
        s.setActiveIndex(0);
        s.setTurnNumber(1);
        s.setDice(3, 4);
        s.setPhase(TurnPhase.ACTION);
    }

    /** Puts a piece on the board without any rule check. */
    public static void put(GameState s, Player owner, BuildingType type, int location) {
        s.getBoard().place(type.create(owner, location));
    }

    public static void give(Player p, ResourceBundle b) {
        p.addResources(b);
    }

    public static ResourceBundle all(int each) {
        ResourceBundle.Builder b = ResourceBundle.builder();
        for (ResourceType t : ResourceType.values()) {
            b.add(t, each);
        }
        return b.build();
    }

    /** Id of the edge between two vertices. */
    public static int edgeBetween(Board b, int v1, int v2) {
        for (int e : b.getVertex(v1).getEdgeIds()) {
            if (b.getEdge(e).touches(v2)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Vertices " + v1 + " and " + v2 + " are not neighbours");
    }

    /** A simple path of vertices of the given length (number of edges), starting at {@code start}. */
    public static List<Integer> path(Board b, int start, int edges) {
        List<Integer> path = new ArrayList<>(List.of(start));
        while (path.size() <= edges) {
            int last = path.get(path.size() - 1);
            int next = -1;
            for (int n : b.getVertex(last).getNeighbourIds()) {
                if (!path.contains(n)) {
                    next = n;
                    break;
                }
            }
            if (next < 0) {
                throw new IllegalStateException("Cannot extend path");
            }
            path.add(next);
        }
        return path;
    }

    /** A productive inner tile (not on the coast) with its number, for production tests. */
    public static HexTile innerTile(Board b, int number) {
        for (HexTile t : b.getTiles()) {
            if (t.getNumber() == number) {
                return t;
            }
        }
        throw new IllegalArgumentException("No tile with number " + number);
    }

    /** The first vertex of a tile that touches only that tile among tiles with {@code number}. */
    public static int cornerOf(HexTile t) {
        return t.getVertexIds().get(0);
    }

    public static Vertex vertex(GameState s, int id) {
        return s.getBoard().getVertex(id);
    }

    /** A game played by computer players for {@code steps} planner steps (never past the end). */
    public static GameState midGame(int players, long seed, int steps) {
        GameState s = newGame(players, seed);
        ComputerAgent agent = new ComputerAgent();
        GameEngine e = new GameEngine(s, new Random(seed), p -> agent);
        ComputerTurnPlanner planner = new ComputerTurnPlanner();
        try {
            for (int i = 0; i < steps && !s.isGameOver(); i++) {
                planner.step(e);
            }
        } catch (GameRuleException ex) {
            throw new AssertionError("The computer broke a rule: " + ex.getMessage(), ex);
        }
        return s;
    }

    /** The saved form of a state without the time stamp, for comparing two states. */
    public static String snapshot(GameState s) {
        Map<String, Object> json = GameStateCodec.encode(s);
        json.remove("savedAt");
        return Json.write(json);
    }
}
