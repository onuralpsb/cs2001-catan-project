package edu.cs2001.catan.logic.ai;

import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Shared evaluation helpers for the computer player. */
final class Goals {

    private Goals() {
    }

    /** Costs the computer works towards, most valuable first. */
    static List<ResourceBundle> goalCosts(GameState s, Player p) {
        List<ResourceBundle> goals = new ArrayList<>();
        Board b = s.getBoard();
        if (b.count(p, BuildingType.SETTLEMENT) > 0 && b.count(p, BuildingType.CITY) < BuildingType.CITY.getPieceLimit()) {
            goals.add(BuildingType.CITY.getCost());
        }
        if (b.count(p, BuildingType.SETTLEMENT) < BuildingType.SETTLEMENT.getPieceLimit()) {
            goals.add(BuildingType.SETTLEMENT.getCost());
        }
        if (!s.getDevelopmentDeck().isEmpty()) {
            goals.add(GameState.DEVELOPMENT_CARD_COST);
        }
        return goals;
    }

    /** Smallest number of missing cards over all goals. */
    static int missingForBestGoal(GameState s, Player p, ResourceBundle hand) {
        int best = Integer.MAX_VALUE;
        for (ResourceBundle cost : goalCosts(s, p)) {
            best = Math.min(best, hand.missing(cost).total());
        }
        return best == Integer.MAX_VALUE ? 0 : best;
    }

    /** Resources the player already produces from their buildings. */
    static Set<ResourceType> produced(Board b, Player p) {
        Set<ResourceType> set = EnumSet.noneOf(ResourceType.class);
        b.getBuildingsOf(p).forEach(building -> {
            for (int h : b.getVertex(building.getLocation()).getHexIds()) {
                ResourceType r = b.getTile(h).getTerrain().getResource();
                if (r != null) {
                    set.add(r);
                }
            }
        });
        return set;
    }

    /** Value of a settlement spot: dice probability of its tiles, new resources and harbors. */
    static double vertexScore(Board b, Player p, int vertexId) {
        Set<ResourceType> have = produced(b, p);
        double score = 0;
        Set<ResourceType> fresh = EnumSet.noneOf(ResourceType.class);
        for (int h : b.getVertex(vertexId).getHexIds()) {
            HexTile t = b.getTile(h);
            score += t.getPips();
            ResourceType r = t.getTerrain().getResource();
            if (r != null && !have.contains(r)) {
                fresh.add(r);
            }
        }
        score += 1.5 * fresh.size();
        if (!b.getHarborsAt(vertexId).isEmpty()) {
            score += 1;
        }
        return score;
    }

    /** True if a settlement could one day stand here (free and the distance rule holds). */
    static boolean potentialSite(Board b, int vertexId) {
        if (b.getBuildingAt(vertexId).isPresent()) {
            return false;
        }
        for (int n : b.getVertex(vertexId).getNeighbourIds()) {
            if (b.getBuildingAt(n).isPresent()) {
                return false;
            }
        }
        return true;
    }
}
