package edu.cs2001.catan.logic.ai;

import edu.cs2001.catan.logic.GameEngine;
import edu.cs2001.catan.model.Award;
import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.Building;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.DevCardChoice;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.DevelopmentCardKind;
import edu.cs2001.catan.model.Edge;
import edu.cs2001.catan.model.GameRuleException;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Player;
import edu.cs2001.catan.model.ResourceBundle;
import edu.cs2001.catan.model.ResourceType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Plays the active computer player's turn one action at a time, so the GUI can show each move.
 * Every action goes through the public engine commands, so the computer obeys the same rules
 * as a human. Bank trades are limited per turn so a turn always ends.
 */
public final class ComputerTurnPlanner {

    static final int MAX_BANK_TRADES_PER_TURN = 3;

    private int tradeTurn = -1;
    private int tradesThisTurn;

    /**
     * Performs one action for the active (computer) player.
     *
     * @return a short description for the status bar
     */
    public String step(GameEngine engine) throws GameRuleException {
        GameState s = engine.getState();
        Player me = s.getActivePlayer();
        if (tradeTurn != s.getTurnNumber()) {
            tradeTurn = s.getTurnNumber();
            tradesThisTurn = 0;
        }
        return switch (s.getPhase()) {
            case SETUP_SETTLEMENT -> {
                engine.placeSetupSettlement(bestSettlementSpot(engine, me));
                yield me.getName() + " placed a settlement.";
            }
            case SETUP_ROAD -> {
                engine.placeSetupRoad(bestRoad(engine, me));
                yield me.getName() + " placed a road.";
            }
            case ROLL -> {
                Optional<DevelopmentCard> knight = playable(engine, DevelopmentCardKind.KNIGHT);
                if (knight.isPresent() && robberHurtsMe(s, me)) {
                    engine.playDevelopmentCard(knight.get().getId(), DevCardChoice.NONE);
                    yield me.getName() + " played a Knight.";
                }
                int total = engine.rollDice();
                yield me.getName() + " rolled " + total + ".";
            }
            case MOVE_ROBBER -> {
                int tile = bestRobberTile(engine, me);
                List<Player> victims = engine.robberVictims(tile);
                Player victim = victims.stream()
                        .max(Comparator.comparingInt((Player p) -> s.getPublicVictoryPoints(p)).thenComparingInt(Player::getHandSize))
                        .orElse(null);
                engine.moveRobber(tile, victim);
                yield me.getName() + " moved the robber.";
            }
            case ACTION -> actionStep(engine, me);
            case GAME_OVER -> "The game is over.";
        };
    }

    private String actionStep(GameEngine engine, Player me) throws GameRuleException {
        GameState s = engine.getState();
        String played = maybePlayCard(engine, me);
        if (played != null) {
            return played;
        }
        if (s.getFreeRoads() > 0 && !engine.legalLocations(BuildingType.ROAD).isEmpty()) {
            engine.build(BuildingType.ROAD, bestRoad(engine, me));
            return me.getName() + " built a free road.";
        }
        List<Integer> cities = engine.legalLocations(BuildingType.CITY);
        if (!cities.isEmpty() && me.canAfford(BuildingType.CITY.getCost())) {
            engine.build(BuildingType.CITY, best(cities, v -> productionScore(s.getBoard(), v)));
            return me.getName() + " built a city.";
        }
        List<Integer> sites = engine.legalLocations(BuildingType.SETTLEMENT);
        if (!sites.isEmpty() && me.canAfford(BuildingType.SETTLEMENT.getCost())) {
            engine.build(BuildingType.SETTLEMENT, bestSettlementSpot(engine, me));
            return me.getName() + " built a settlement.";
        }
        boolean needsRoad = sites.isEmpty() && engine.piecesLeft(me, BuildingType.SETTLEMENT) > 0;
        if (needsRoad && me.canAfford(BuildingType.ROAD.getCost()) && !engine.legalLocations(BuildingType.ROAD).isEmpty()) {
            engine.build(BuildingType.ROAD, bestRoad(engine, me));
            return me.getName() + " built a road.";
        }
        if (!s.getDevelopmentDeck().isEmpty() && me.canAfford(GameState.DEVELOPMENT_CARD_COST)
                && (cities.isEmpty() || me.getCount(ResourceType.ORE) > 3)) {
            engine.buyDevelopmentCard();
            return me.getName() + " bought a development card.";
        }
        if (tradesThisTurn < MAX_BANK_TRADES_PER_TURN) {
            String traded = maybeBankTrade(engine, me, !cities.isEmpty(), !sites.isEmpty(), needsRoad);
            if (traded != null) {
                tradesThisTurn++;
                return traded;
            }
        }
        engine.endTurn();
        return me.getName() + " ended the turn.";
    }

    // =============================================================================
    // Development cards
    // =============================================================================

    private static Optional<DevelopmentCard> playable(GameEngine engine, DevelopmentCardKind kind) {
        Player me = engine.getState().getActivePlayer();
        return me.getDevelopmentCards().stream()
                .filter(c -> c.getKind() == kind && engine.canPlayNow(c)).findFirst();
    }

    private String maybePlayCard(GameEngine engine, Player me) throws GameRuleException {
        GameState s = engine.getState();
        if (s.isDevelopmentCardPlayed()) {
            return null;
        }
        Optional<DevelopmentCard> knight = playable(engine, DevelopmentCardKind.KNIGHT);
        if (knight.isPresent() && (robberHurtsMe(s, me) || knightWinsArmy(s, me))) {
            engine.playDevelopmentCard(knight.get().getId(), DevCardChoice.NONE);
            return me.getName() + " played a Knight.";
        }
        Optional<DevelopmentCard> monopoly = playable(engine, DevelopmentCardKind.MONOPOLY);
        if (monopoly.isPresent()) {
            ResourceType best = null;
            int bestCount = 0;
            for (ResourceType t : ResourceType.values()) {
                int held = s.getPlayers().stream().filter(p -> p != me).mapToInt(p -> p.getCount(t)).sum();
                if (held > bestCount) {
                    best = t;
                    bestCount = held;
                }
            }
            if (best != null && bestCount >= 3) {
                engine.playDevelopmentCard(monopoly.get().getId(), DevCardChoice.of(best));
                return me.getName() + " played Monopoly.";
            }
        }
        Optional<DevelopmentCard> windfall = playable(engine, DevelopmentCardKind.WINDFALL);
        if (windfall.isPresent()) {
            ResourceBundle target = Goals.goalCosts(s, me).stream().findFirst().orElse(BuildingType.CITY.getCost());
            List<ResourceType> wanted = new ArrayList<>();
            ResourceBundle missing = me.getHand().missing(target);
            for (ResourceType t : ResourceType.values()) {
                for (int i = 0; i < missing.get(t); i++) {
                    wanted.add(t);
                }
            }
            ResourceType first = wanted.size() > 0 ? wanted.get(0) : ResourceType.ORE;
            ResourceType second = wanted.size() > 1 ? wanted.get(1) : ResourceType.GRAIN;
            if (s.getBankCount(first) > 0 && s.getBankCount(second) > (first == second ? 1 : 0)) {
                engine.playDevelopmentCard(windfall.get().getId(), DevCardChoice.of(first, second));
                return me.getName() + " played Windfall.";
            }
        }
        Optional<DevelopmentCard> roads = playable(engine, DevelopmentCardKind.ROAD_BUILDERS);
        if (roads.isPresent() && engine.legalLocations(BuildingType.SETTLEMENT).isEmpty()
                && engine.piecesLeft(me, BuildingType.SETTLEMENT) > 0 && engine.placeableRoadCount() > 0) {
            engine.playDevelopmentCard(roads.get().getId(), DevCardChoice.NONE);
            return me.getName() + " played Road Builders.";
        }
        return null;
    }

    private static ResourceType firstOf(ResourceBundle b, ResourceType fallback) {
        for (ResourceType t : ResourceType.values()) {
            if (b.get(t) > 0) {
                return t;
            }
        }
        return fallback;
    }

    private static boolean robberHurtsMe(GameState s, Player me) {
        return s.getBoard().ownersAround(s.getBoard().getRobberHexId()).contains(me);
    }

    private static boolean knightWinsArmy(GameState s, Player me) {
        int mine = me.getKnightsPlayed() + 1;
        Player holder = s.getAwardHolder(Award.LARGEST_ARMY).orElse(null);
        return holder != me && mine >= 3 && (holder == null || mine > holder.getKnightsPlayed());
    }

    // =============================================================================
    // Trading with the bank
    // =============================================================================

    private String maybeBankTrade(GameEngine engine, Player me, boolean citySpot, boolean settlementSpot, boolean needsRoad) throws GameRuleException {
        GameState s = engine.getState();
        ResourceBundle goal = null;
        if (citySpot) {
            goal = BuildingType.CITY.getCost();
        } else if (settlementSpot) {
            goal = BuildingType.SETTLEMENT.getCost();
        } else if (needsRoad && !engine.legalLocations(BuildingType.ROAD).isEmpty()) {
            goal = BuildingType.ROAD.getCost();
        } else if (!s.getDevelopmentDeck().isEmpty()) {
            goal = GameState.DEVELOPMENT_CARD_COST;
        }
        if (goal == null) {
            return null;
        }
        ResourceBundle missing = me.getHand().missing(goal);
        if (missing.isEmpty() || missing.total() > 2) {
            return null;
        }
        ResourceType want = firstOf(missing, null);
        if (want == null || s.getBankCount(want) == 0) {
            return null;
        }
        for (ResourceType give : ResourceType.values()) {
            int spare = me.getCount(give) - goal.get(give);
            if (give != want && spare >= engine.bankRate(give)) {
                engine.bankTrade(give, want);
                return me.getName() + " traded with the bank.";
            }
        }
        return null;
    }

    // =============================================================================
    // Choosing places
    // =============================================================================

    private static int bestSettlementSpot(GameEngine engine, Player me) {
        Board b = engine.getState().getBoard();
        return best(engine.legalLocations(BuildingType.SETTLEMENT), v -> Goals.vertexScore(b, me, v));
    }

    /** Road whose far end leads to the most valuable future settlement site. */
    private static int bestRoad(GameEngine engine, Player me) {
        Board b = engine.getState().getBoard();
        return best(engine.legalLocations(BuildingType.ROAD), e -> roadScore(b, me, b.getEdge(e)));
    }

    private static double roadScore(Board b, Player me, Edge e) {
        double best = 0;
        for (int end : new int[]{e.getVertexA(), e.getVertexB()}) {
            if (b.getBuildingAt(end).map(x -> x.getOwner() == me).orElse(false)) {
                continue; // the end we come from
            }
            if (Goals.potentialSite(b, end)) {
                best = Math.max(best, Goals.vertexScore(b, me, end) + 0.5);
            }
            for (int next : b.getVertex(end).getNeighbourIds()) {
                if (Goals.potentialSite(b, next)) {
                    best = Math.max(best, Goals.vertexScore(b, me, next));
                }
            }
        }
        return best;
    }

    private static double productionScore(Board b, int vertexId) {
        double score = 0;
        for (int h : b.getVertex(vertexId).getHexIds()) {
            score += b.getTile(h).getPips();
        }
        return score;
    }

    /** The tile where the robber hurts the opponents most and the computer not at all. */
    private static int bestRobberTile(GameEngine engine, Player me) {
        GameState s = engine.getState();
        Board b = s.getBoard();
        return best(engine.legalRobberTiles(), tileId -> {
            HexTile t = b.getTile(tileId);
            double score = 0;
            for (int v : t.getVertexIds()) {
                Optional<Building> building = b.getBuildingAt(v);
                if (building.isEmpty()) {
                    continue;
                }
                Player owner = building.get().getOwner();
                double weight = building.get().getProduction() * t.getPips();
                score += owner == me ? -10 * weight - 5 : weight * (1 + s.getPublicVictoryPoints(owner) / 5.0);
            }
            return score + (engine.robberVictims(tileId).isEmpty() ? 0 : 1);
        });
    }

    private interface Score {
        double of(int location);
    }

    /** Highest-scoring location; ties go to the lowest id, so games are reproducible. */
    private static int best(List<Integer> locations, Score score) {
        if (locations.isEmpty()) {
            throw new IllegalStateException("No legal location");
        }
        int best = locations.get(0);
        double bestScore = score.of(best);
        for (int loc : locations) {
            double v = score.of(loc);
            if (v > bestScore) {
                best = loc;
                bestScore = v;
            }
        }
        return best;
    }
}
