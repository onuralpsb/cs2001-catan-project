package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameState;

import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/** Refilling the 5-card market and the "five identical cards" rule. */
public final class MarketRules {

    private static final int MAX_RESHUFFLES = 50;

    private MarketRules() {
    }

    /** Fills empty market slots from the building deck, then applies the five-identical rule. */
    public static void refill(GameState state, Random random, Consumer<String> log) {
        while (state.getMarket().size() < GameState.MARKET_SIZE && !state.getBuildingDeck().isEmpty()) {
            state.addToMarket(state.getBuildingDeck().draw());
        }
        fixFiveIdentical(state, random, log);
    }

    /**
     * If all 5 face-up cards are the same, they are shuffled back into the building deck and
     * 5 new cards are revealed. Stops if the remaining cards cannot produce a different market.
     */
    public static void fixFiveIdentical(GameState state, Random random, Consumer<String> log) {
        int attempts = 0;
        while (isFiveIdentical(state.getMarket()) && attempts < MAX_RESHUFFLES) {
            BuildingType type = state.getMarket().get(0).getType();
            boolean otherTypeLeft = state.getBuildingDeck().getCards().stream().anyMatch(c -> c.getType() != type);
            if (!otherTypeLeft) {
                log.accept("Market shows five " + type + " cards, but no other card type is left to reveal.");
                return;
            }
            attempts++;
            state.getBuildingDeck().addAllToBottom(state.clearMarket());
            state.getBuildingDeck().shuffle(random);
            for (int i = 0; i < GameState.MARKET_SIZE && !state.getBuildingDeck().isEmpty(); i++) {
                state.addToMarket(state.getBuildingDeck().draw());
            }
            log.accept("Market showed five " + type + " cards: they were shuffled back and 5 new cards revealed.");
        }
    }

    public static boolean isFiveIdentical(List<BuildingCard> market) {
        if (market.size() != GameState.MARKET_SIZE) {
            return false;
        }
        BuildingType first = market.get(0).getType();
        return market.stream().allMatch(c -> c.getType() == first);
    }
}
