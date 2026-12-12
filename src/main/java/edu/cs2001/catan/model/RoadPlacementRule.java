package edu.cs2001.catan.model;

import java.util.Optional;

/**
 * Roads go on free edges and must connect to the player's network: one end touches their own
 * settlement or city, or one of their roads at a vertex that no opponent has built on.
 * In the setup rounds the road must touch the settlement that was just placed.
 */
public final class RoadPlacementRule implements PlacementRule {

    @Override
    public void check(Board board, Player player, int edgeId, PlacementContext context) throws GameRuleException {
        if (!Board.isEdgeId(edgeId)) {
            throw new GameRuleException("There is no path there.");
        }
        if (board.getRoadAt(edgeId).isPresent()) {
            throw new GameRuleException("There is already a road on this path.");
        }
        Edge edge = board.getEdge(edgeId);
        if (context.setup()) {
            if (!edge.touches(context.anchorVertex())) {
                throw new GameRuleException("In the setup rounds the road must touch the settlement you just placed.");
            }
            return;
        }
        if (!connectsAt(board, player, edge, edge.getVertexA()) && !connectsAt(board, player, edge, edge.getVertexB())) {
            throw new GameRuleException("A road must connect to one of your roads, settlements or cities.");
        }
    }

    private static boolean connectsAt(Board board, Player player, Edge edge, int vertexId) {
        Optional<Building> building = board.getBuildingAt(vertexId);
        if (building.isPresent()) {
            // own building connects; an opponent's building cuts the network at this vertex
            return building.get().getOwner() == player;
        }
        for (int other : board.getVertex(vertexId).getEdgeIds()) {
            if (other != edge.getId() && board.getRoadAt(other).map(r -> r.getOwner() == player).orElse(false)) {
                return true;
            }
        }
        return false;
    }
}
