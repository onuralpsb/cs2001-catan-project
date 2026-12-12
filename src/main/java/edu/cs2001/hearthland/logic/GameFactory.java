package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.EventCard;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceCard;
import edu.cs2001.hearthland.model.Road;
import edu.cs2001.hearthland.model.Settlement;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Creates a new game following the setup section of the rules. */
public final class GameFactory {

    public static final int STARTING_RESOURCES = 2;

    private GameFactory() {
    }

    /**
     * Builds the initial state.
     *
     * @throws IllegalArgumentException if the setup is invalid (message lists all problems)
     */
    public static GameState newGame(GameSetup setup, Random random) {
        List<String> errors = setup.validate();
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
        List<Player> players = new ArrayList<>();
        for (int i = 0; i < setup.players().size(); i++) {
            PlayerSpec spec = setup.players().get(i);
            players.add(new Player("P" + (i + 1), spec.name(), spec.kind()));
        }
        GameState state = new GameState(players, setup.metropolisSide());
        CardFactory.CardSet cards = CardFactory.createCardSet(setup.metropolisSide());

        // 1. Building deck and the 5-card market
        List<BuildingCard> buildings = new ArrayList<>(cards.buildingDeck());
        state.getBuildingDeck().addAllToBottom(buildings);
        state.getBuildingDeck().shuffle(random);
        if (setup.recommendedMarket()) {
            takeIntoMarket(state, BuildingType.SETTLEMENT);
            takeIntoMarket(state, BuildingType.SETTLEMENT);
            takeIntoMarket(state, BuildingType.KNIGHT);
            takeIntoMarket(state, BuildingType.ROAD);
            takeIntoMarket(state, BuildingType.CITY);
        }
        MarketRules.refill(state, random, state::addLog);

        // 2. Metropolis supply (always available next to the market)
        for (Metropolis m : cards.metropolises()) {
            state.addToMetropolisSupply(m);
        }

        // 3. Event deck
        for (EventCard e : cards.events()) {
            state.getEventDeck().addToBottom(e);
        }
        state.getEventDeck().shuffle(random);

        // 4. Resource deck, 2 cards for every player
        for (ResourceCard r : cards.resources()) {
            state.getResourceDeck().addToBottom(r);
        }
        state.getResourceDeck().shuffle(random);
        for (Player p : players) {
            for (int i = 0; i < STARTING_RESOURCES; i++) {
                p.addToHand(state.getResourceDeck().draw());
            }
        }

        // 5. Starting settlements (one marks the first player) and starting roads
        List<Settlement> startSettlements = new ArrayList<>(cards.startingSettlements());
        List<Road> startRoads = new ArrayList<>(cards.startingRoads());
        while (startSettlements.size() > players.size()) {
            List<Settlement> unmarked = startSettlements.stream()
                    .filter(s -> !s.getId().equals(CardFactory.FIRST_PLAYER_SETTLEMENT_ID)).toList();
            Settlement removed = unmarked.get(random.nextInt(unmarked.size()));
            startSettlements.remove(removed);
            state.addToBox(removed);
        }
        while (startRoads.size() > players.size()) {
            state.addToBox(startRoads.remove(startRoads.size() - 1));
        }
        java.util.Collections.shuffle(startSettlements, random);
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            Settlement s = startSettlements.get(i);
            s.placeInto(p.getTableau(), null);
            startRoads.get(i).placeInto(p.getTableau(), null);
            if (s.getId().equals(CardFactory.FIRST_PLAYER_SETTLEMENT_ID)) {
                state.setActiveIndex(i);
            }
        }

        state.addLog("New game: " + players.size() + " players, metropolis side " + setup.metropolisSide() + ".");
        state.addLog(state.getActivePlayer().getName() + " holds the marked starting settlement and begins.");
        state.addLog("Turn 1: " + state.getActivePlayer().getName() + ".");
        return state;
    }

    private static void takeIntoMarket(GameState state, BuildingType type) {
        BuildingCard card = state.getBuildingDeck().getCards().stream()
                .filter(c -> c.getType() == type).findFirst()
                .orElseThrow(() -> new IllegalStateException("No " + type + " left in building deck"));
        state.getBuildingDeck().removeById(card.getId());
        state.addToMarket(card);
    }
}
