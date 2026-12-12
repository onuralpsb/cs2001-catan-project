package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.Card;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.SettlementSite;
import edu.cs2001.hearthland.model.TurnPhase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Checks the invariants of a game state. Used before a loaded game replaces the current one,
 * and by the automated tests after every simulated action.
 */
public final class StateValidator {

    private StateValidator() {
    }

    /** @return list of problems; empty if the state is consistent */
    public static List<String> validate(GameState state) {
        List<String> problems = new ArrayList<>();
        checkCards(state, problems);
        checkPlayers(state, problems);
        checkMarket(state, problems);
        checkAwards(state, problems);
        checkTurn(state, problems);
        return problems;
    }

    private static void checkCards(GameState state, List<String> problems) {
        Map<String, Integer> seen = new HashMap<>();
        List<Card> all = new ArrayList<>();
        all.addAll(state.getResourceDeck().getCards());
        all.addAll(state.getResourceDiscard().getCards());
        all.addAll(state.getBuildingDeck().getCards());
        all.addAll(state.getMarket());
        all.addAll(state.getMetropolisSupply());
        all.addAll(state.getEventDeck().getCards());
        all.addAll(state.getEventDiscard().getCards());
        all.addAll(state.getBox());
        for (Player p : state.getPlayers()) {
            all.addAll(p.getHand());
            all.addAll(p.getTableau().getAllCards());
        }
        for (Card c : all) {
            seen.merge(c.getId(), 1, Integer::sum);
        }
        seen.forEach((id, n) -> {
            if (n > 1) {
                problems.add("Card " + id + " appears " + n + " times.");
            }
        });
        Set<String> expected = CardFactory.createCardSet(state.getMetropolisSide()).byId().keySet();
        Set<String> missing = new HashSet<>(expected);
        missing.removeAll(seen.keySet());
        if (!missing.isEmpty()) {
            problems.add("Missing cards: " + new java.util.TreeSet<>(missing) + ".");
        }
        Set<String> unknown = new HashSet<>(seen.keySet());
        unknown.removeAll(expected);
        if (!unknown.isEmpty()) {
            problems.add("Unknown cards: " + new java.util.TreeSet<>(unknown) + ".");
        }
        for (Card c : all) {
            if (c instanceof Metropolis m && m.getPower().getSide() != state.getMetropolisSide()) {
                problems.add("Metropolis " + m.getId() + " uses the wrong side.");
            }
        }
    }

    private static void checkPlayers(GameState state, List<String> problems) {
        int startingSettlements = 0;
        for (Player p : state.getPlayers()) {
            long startRoads = p.getTableau().getRoads().stream().filter(BuildingCard::isStartingCard).count();
            if (startRoads != 1) {
                problems.add(p.getName() + " must have exactly one starting road, has " + startRoads + ".");
            }
            long startSet = p.getTableau().getSites().stream()
                    .filter(s -> s.getStack().get(0).isStartingCard()).count();
            startingSettlements += (int) startSet;
            if (startSet != 1) {
                problems.add(p.getName() + " must have exactly one starting settlement, has " + startSet + ".");
            }
            for (SettlementSite site : p.getTableau().getSites()) {
                List<BuildingCard> stack = site.getStack();
                for (int i = 0; i < stack.size(); i++) {
                    BuildingType expected = i == 0 ? BuildingType.SETTLEMENT
                            : i == 1 ? BuildingType.CITY : BuildingType.METROPOLIS;
                    if (i > 2 || stack.get(i).getType() != expected) {
                        problems.add(p.getName() + " has an invalid building stack at site " + site.getId() + ".");
                        break;
                    }
                }
            }
        }
        long boxedSettlements = state.getBox().stream().filter(c -> c.getType() == BuildingType.SETTLEMENT).count();
        long boxedRoads = state.getBox().stream().filter(c -> c.getType() == BuildingType.ROAD).count();
        int unused = CardFactory.STARTING_PAIRS - state.getPlayers().size();
        if (boxedSettlements != unused || boxedRoads != unused) {
            problems.add("Exactly " + unused + " unused starting settlement(s) and road(s) must be in the box.");
        }
        if (state.getBox().stream().anyMatch(c -> c.getId().equals(CardFactory.FIRST_PLAYER_SETTLEMENT_ID))) {
            problems.add("The first-player settlement must not be in the box.");
        }
        if (startingSettlements != state.getPlayers().size()) {
            problems.add("Every player needs one starting settlement.");
        }
    }

    private static void checkMarket(GameState state, List<String> problems) {
        if (state.getMarket().size() > GameState.MARKET_SIZE) {
            problems.add("The market holds more than " + GameState.MARKET_SIZE + " cards.");
        }
        if (state.getMarket().size() < GameState.MARKET_SIZE && !state.getBuildingDeck().isEmpty()) {
            problems.add("The market is not full although the building deck still has cards.");
        }
        for (BuildingCard c : state.getMarket()) {
            if (c.isStartingCard() || c.getType() == BuildingType.METROPOLIS) {
                problems.add(c.getId() + " cannot be in the market.");
            }
        }
        for (BuildingCard c : state.getBuildingDeck().getCards()) {
            if (c.isStartingCard() || c.getType() == BuildingType.METROPOLIS) {
                problems.add(c.getId() + " cannot be in the building deck.");
            }
        }
    }

    private static void checkAwards(GameState state, List<String> problems) {
        for (Award a : Award.values()) {
            Optional<Player> holder = state.getAwardHolder(a);
            Optional<Player> expected = AwardResolver.determineHolder(state, a);
            if (holder.isPresent() && a.countFor(holder.get()) < a.getThreshold()) {
                problems.add(holder.get().getName() + " holds " + a + " without " + a.getThreshold() + " "
                        + a.getUnit() + ".");
            } else if (!holder.equals(expected)) {
                problems.add(a + " is held by the wrong player.");
            }
        }
    }

    private static void checkTurn(GameState state, List<String> problems) {
        if (state.getPhase() == TurnPhase.PRODUCTION && (state.isTradeUsed() || state.isExchangeUsed())) {
            problems.add("Trade/exchange cannot be used before production.");
        }
        if (state.getPhase() == TurnPhase.GAME_OVER) {
            if (state.getWinner().isEmpty()) {
                problems.add("A finished game must have a winner.");
            } else if (state.getVictoryPoints(state.getWinner().get()) < GameState.WINNING_POINTS) {
                problems.add("The winner has fewer than " + GameState.WINNING_POINTS + " victory points.");
            }
        } else {
            if (state.getWinner().isPresent()) {
                problems.add("A running game cannot have a winner.");
            }
            for (Player p : state.getPlayers()) {
                if (p != state.getActivePlayer() && state.getVictoryPoints(p) >= GameState.WINNING_POINTS) {
                    // possible only transiently; a loaded game should not contain it
                    problems.add(p.getName() + " has " + GameState.WINNING_POINTS + "+ points while not active.");
                }
            }
            if (state.getVictoryPoints(state.getActivePlayer()) >= GameState.WINNING_POINTS) {
                problems.add("The active player has already reached the winning score.");
            }
        }
    }
}
