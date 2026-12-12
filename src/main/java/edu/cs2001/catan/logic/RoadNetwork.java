package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.Building;
import edu.cs2001.catan.model.Edge;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.Road;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Longest continuous road of a player: the longest trail through their roads in which no road
 * is used twice. An opponent's settlement or city on a vertex breaks the road there.
 */
public final class RoadNetwork {

    private RoadNetwork() {
    }

    public static int longestRoad(Board board, Player player) {
        int best = 0;
        Set<Integer> used = new HashSet<>();
        for (Road road : board.getRoadsOf(player)) {
            Edge e = board.getEdge(road.getLocation());
            used.add(e.getId());
            best = Math.max(best, 1 + extend(board, player, e.getVertexB(), used));
            best = Math.max(best, 1 + extend(board, player, e.getVertexA(), used));
            used.remove(e.getId());
        }
        return best;
    }

    /** Longest continuation from {@code vertex} using roads not yet in {@code used}. */
    private static int extend(Board board, Player player, int vertex, Set<Integer> used) {
        Optional<Building> b = board.getBuildingAt(vertex);
        if (b.isPresent() && b.get().getOwner() != player) {
            return 0;
        }
        int best = 0;
        for (int edgeId : board.getVertex(vertex).getEdgeIds()) {
            if (used.contains(edgeId) || board.getRoadAt(edgeId).map(r -> r.getOwner() != player).orElse(true)) {
                continue;
            }
            used.add(edgeId);
            best = Math.max(best, 1 + extend(board, player, board.getEdge(edgeId).otherEnd(vertex), used));
            used.remove(edgeId);
        }
        return best;
    }
}
