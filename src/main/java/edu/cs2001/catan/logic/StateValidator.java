package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Award;
import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.Building;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.DevelopmentCardKind;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.Road;
import edu.cs2001.catan.model.Terrain;
import edu.cs2001.catan.model.TurnPhase;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Checks that a game state could have been reached by legal play: card totals, board contents,
 * pieces, development cards, awards, phase and winner. Used when a save file is loaded and
 * after every action in the automated full-game simulation.
 */
public final class StateValidator {

    private StateValidator() {
    }

    /** All problems found; an empty list means the state is consistent. */
    public static List<String> validate(GameState s) {
        List<String> errors = new ArrayList<>();
        checkBoard(s, errors);
        checkCards(s, errors);
        checkPieces(s, errors);
        checkDevelopmentCards(s, errors);
        checkTurn(s, errors);
        checkAwards(s, errors);
        return errors;
    }

    private static void checkBoard(GameState s, List<String> errors) {
        Board b = s.getBoard();
        Map<Terrain, Integer> counts = b.terrainCounts();
        for (Terrain t : Terrain.values()) {
            if (counts.getOrDefault(t, 0) != t.getTileCount()) {
                errors.add("The board must have " + t.getTileCount() + " " + t + " tile(s), found " + counts.getOrDefault(t, 0) + ".");
            }
        }
        List<Integer> numbers = new ArrayList<>();
        for (HexTile t : b.getTiles()) {
            if (t.getNumber() != 0) {
                numbers.add(t.getNumber());
            }
        }
        numbers.sort(null);
        if (!numbers.equals(Board.NUMBER_TOKENS)) {
            errors.add("The number tokens on the board are not the standard set " + Board.NUMBER_TOKENS + ".");
        }
        Map<ResourceType, Integer> special = new EnumMap<>(ResourceType.class);
        int generic = 0;
        for (var h : b.getHarbors()) {
            if (h.isGeneric()) {
                generic++;
            } else {
                special.merge(h.resource(), 1, Integer::sum);
            }
        }
        if (generic != 4 || special.size() != ResourceType.values().length || special.values().stream().anyMatch(n -> n != 1)) {
            errors.add("The board needs four 3:1 harbors and one 2:1 harbor for each resource.");
        }
    }

    private static void checkCards(GameState s, List<String> errors) {
        for (ResourceType t : ResourceType.values()) {
            int bank = s.getBankCount(t);
            if (bank < 0) {
                errors.add("The players hold more than " + ResourceType.BANK_COPIES + " " + t + " cards.");
            }
        }
    }

    private static void checkPieces(GameState s, List<String> errors) {
        Board b = s.getBoard();
        for (Player p : s.getPlayers()) {
            for (BuildingType type : BuildingType.values()) {
                int n = b.count(p, type);
                if (n > type.getPieceLimit()) {
                    errors.add(p.getName() + " has " + n + " " + type + " pieces; the limit is " + type.getPieceLimit() + ".");
                }
            }
        }
        for (Building building : b.getBuildings()) {
            if (!s.getPlayers().contains(building.getOwner())) {
                errors.add("A building belongs to a player who is not in the game.");
            }
            for (int n : b.getVertex(building.getLocation()).getNeighbourIds()) {
                if (b.getBuildingAt(n).isPresent() && n > building.getLocation()) {
                    errors.add("Buildings on vertices " + building.getLocation() + " and " + n + " break the distance rule.");
                }
            }
        }
        for (Road road : b.getRoads()) {
            if (!connected(b, road)) {
                errors.add(road.getOwner().getName() + "'s road on edge " + road.getLocation() + " is not connected to their network.");
            }
        }
        TurnPhase phase = s.getPhase();
        int settlements = 0;
        int roads = b.getRoads().size();
        int cities = 0;
        for (Building building : b.getBuildings()) {
            if (building.getType() == BuildingType.CITY) {
                cities++;
            } else {
                settlements++;
            }
        }
        if (phase.isSetup()) {
            int expectedSettlements = s.getSetupStep() + (phase == TurnPhase.SETUP_ROAD ? 1 : 0);
            if (settlements != expectedSettlements || roads != s.getSetupStep() || cities != 0) {
                errors.add("The pieces on the board do not match setup step " + s.getSetupStep() + ".");
            }
        } else {
            for (Player p : s.getPlayers()) {
                if (b.getBuildingsOf(p).size() < 2 || b.getRoadsOf(p).size() < 2) {
                    errors.add(p.getName() + " has fewer pieces than the two setup rounds place.");
                }
            }
        }
    }

    /** One end of the road touches the owner's building or another of their roads. */
    private static boolean connected(Board b, Road road) {
        var edge = b.getEdge(road.getLocation());
        for (int v : new int[]{edge.getVertexA(), edge.getVertexB()}) {
            if (b.getBuildingAt(v).map(x -> x.getOwner() == road.getOwner()).orElse(false)) {
                return true;
            }
            for (int other : b.getVertex(v).getEdgeIds()) {
                if (other != road.getLocation() && b.getRoadAt(other).map(r -> r.getOwner() == road.getOwner()).orElse(false)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void checkDevelopmentCards(GameState s, List<String> errors) {
        List<DevelopmentCard> all = new ArrayList<>(s.getDevelopmentDeck());
        for (Player p : s.getPlayers()) {
            all.addAll(p.getDevelopmentCards());
            all.addAll(p.getPlayedCards());
            for (DevelopmentCard c : p.getPlayedCards()) {
                if (!c.isPlayable()) {
                    errors.add(p.getName() + " has played " + c.getName() + ", which is never played.");
                }
            }
            for (DevelopmentCard c : p.getDevelopmentCards()) {
                if (p.getPurchaseTurn(c.getId()) > s.getTurnNumber()) {
                    errors.add(p.getName() + " bought " + c.getId() + " in a future turn.");
                }
            }
        }
        Set<String> ids = new HashSet<>();
        Map<DevelopmentCardKind, Integer> kinds = new EnumMap<>(DevelopmentCardKind.class);
        for (DevelopmentCard c : all) {
            if (!ids.add(c.getId())) {
                errors.add("Development card " + c.getId() + " appears more than once.");
            }
            kinds.merge(c.getKind(), 1, Integer::sum);
        }
        for (DevelopmentCardKind k : DevelopmentCardKind.values()) {
            if (kinds.getOrDefault(k, 0) != k.getCopies()) {
                errors.add("There must be " + k.getCopies() + " " + k + " cards in total, found " + kinds.getOrDefault(k, 0) + ".");
            }
        }
    }

    private static void checkTurn(GameState s, List<String> errors) {
        TurnPhase phase = s.getPhase();
        if (phase.isSetup()) {
            if (s.getRollTotal() != 0) {
                errors.add("The dice must be unrolled during setup.");
            }
            if (s.isDevelopmentCardPlayed() || s.getFreeRoads() != 0) {
                errors.add("No development card may be played or grant free roads during setup.");
            }
            if (s.getTurnNumber() != 0) {
                errors.add("The turn number must be 0 during setup.");
            }
            if (s.getSetupStep() >= 2 * s.getPlayers().size()) {
                errors.add("The setup step is past the end of the setup rounds.");
            } else if (s.getActiveIndex() != s.setupSeat(s.getSetupStep())) {
                errors.add("The wrong player is active for setup step " + s.getSetupStep() + ".");
            }
            if ((phase == TurnPhase.SETUP_ROAD) != (s.getSetupAnchorVertex() >= 0)) {
                errors.add("The setup road position does not match the phase.");
            } else if (phase == TurnPhase.SETUP_ROAD) {
                var anchor = s.getBoard().getBuildingAt(s.getSetupAnchorVertex());
                if (anchor.isEmpty() || anchor.get().getOwner() != s.getActivePlayer()) {
                    errors.add("The settlement the setup road must touch is missing.");
                }
            }
        } else {
            if (s.getTurnNumber() < 1) {
                errors.add("The turn number must be at least 1 after setup.");
            }
            if (s.getSetupStep() != 2 * s.getPlayers().size()) {
                errors.add("The setup rounds are not complete.");
            }
        }
        if (phase == TurnPhase.ROLL && s.getRollTotal() != 0) {
            errors.add("The dice must not show a roll before the player has rolled.");
        }
        if (phase == TurnPhase.ACTION && s.getRollTotal() == 0) {
            errors.add("The dice must show this turn's roll in the trade-and-build phase.");
        }
        if (phase == TurnPhase.MOVE_ROBBER && s.getPhaseAfterRobber() != TurnPhase.ROLL && s.getPhaseAfterRobber() != TurnPhase.ACTION) {
            errors.add("Invalid phase after moving the robber.");
        }
        if (s.getFreeRoads() > 0 && !s.isDevelopmentCardPlayed()) {
            errors.add("Free roads are only possible after playing Road Builders this turn.");
        }
        if (s.isGameOver() != s.getWinner().isPresent()) {
            errors.add("A finished game must have a winner, and only a finished game has one.");
        }
        s.getWinner().ifPresent(w -> {
            if (s.getTotalVictoryPoints(w) < GameState.WINNING_POINTS) {
                errors.add("The winner has fewer than " + GameState.WINNING_POINTS + " victory points.");
            }
        });
    }

    private static void checkAwards(GameState s, List<String> errors) {
        for (Award a : Award.values()) {
            Player holder = s.getAwardHolder(a).orElse(null);
            Player expected = AwardResolver.resolve(holder, AwardResolver.values(s, a), a.getMinimum());
            if (holder != expected) {
                errors.add(expected == null
                        ? "No player should hold " + a + " in this position."
                        : expected.getName() + " should hold " + a + " in this position.");
            }
        }
    }
}
