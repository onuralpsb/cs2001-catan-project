package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.logic.ai.ComputerAgent;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerAgent;
import edu.cs2001.hearthland.model.PlayerKind;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.ResourceCard;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.model.SettlementSite;
import edu.cs2001.hearthland.model.TurnPhase;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Helpers that put a game into a precise situation while keeping every card in exactly one
 * place (so {@link StateValidator} still passes).
 */
public final class TestFixtures {

    private TestFixtures() {
    }

    /** Complete state as JSON text (without the save timestamp) to prove that nothing changed. */
    public static String snapshot(GameState state) {
        java.util.Map<String, Object> m = edu.cs2001.hearthland.persistence.GameStateCodec.encode(state);
        m.remove("savedAt");
        return edu.cs2001.hearthland.persistence.Json.write(m);
    }

    public static GameSetup setup(int players, MetropolisSide side) {
        List<PlayerSpec> specs = new ArrayList<>();
        String[] names = {"Ada", "Bora", "Cem", "Deniz"};
        for (int i = 0; i < players; i++) {
            specs.add(new PlayerSpec(names[i], i == 0 ? PlayerKind.HUMAN : PlayerKind.COMPUTER));
        }
        return new GameSetup(specs, side, true, 42L);
    }

    public static GameState newState(int players, MetropolisSide side, long seed) {
        return GameFactory.newGame(setup(players, side), new Random(seed));
    }

    public static GameEngine engine(GameState state, PlayerAgent agent) {
        return new GameEngine(state, new Random(7), p -> agent);
    }

    public static GameEngine engine(GameState state) {
        return engine(state, new ComputerAgent());
    }

    /** Active player index 0, phase ACTION, empty hands (cards go to the discard pile). */
    public static void startActionPhaseWithEmptyHands(GameState state) {
        state.setActiveIndex(0);
        state.setPhase(TurnPhase.ACTION);
        for (Player p : state.getPlayers()) {
            clearHand(state, p);
        }
    }

    public static void clearHand(GameState state, Player p) {
        for (ResourceCard c : p.removeResources(p.getResources())) {
            state.getResourceDiscard().addToBottom(c);
        }
    }

    /** Moves resource cards of the given types from the deck/discard into the player's hand. */
    public static void give(GameState state, Player p, ResourceBundle bundle) {
        for (ResourceType t : ResourceType.values()) {
            for (int i = 0; i < bundle.get(t); i++) {
                ResourceCard c = findResource(state, t);
                p.addToHand(c);
            }
        }
    }

    private static ResourceCard findResource(GameState state, ResourceType t) {
        for (ResourceCard c : state.getResourceDeck().getCards()) {
            if (c.getType() == t) {
                return state.getResourceDeck().removeById(c.getId()).orElseThrow();
            }
        }
        for (ResourceCard c : state.getResourceDiscard().getCards()) {
            if (c.getType() == t) {
                return state.getResourceDiscard().removeById(c.getId()).orElseThrow();
            }
        }
        throw new IllegalStateException("No free " + t + " card left");
    }

    /** Makes sure a card of {@code type} is in the market and returns its id. */
    public static String ensureInMarket(GameState state, BuildingType type) {
        for (BuildingCard c : state.getMarket()) {
            if (c.getType() == type) {
                return c.getId();
            }
        }
        BuildingCard wanted = state.getBuildingDeck().getCards().stream()
                .filter(c -> c.getType() == type).findFirst()
                .orElseThrow(() -> new IllegalStateException("No " + type + " in building deck"));
        state.getBuildingDeck().removeById(wanted.getId());
        // put a market card of another type back so the market stays at 5
        BuildingCard out = state.getMarket().get(0);
        state.removeFromMarket(out);
        state.getBuildingDeck().addOnTop(out);
        state.addToMarket(wanted);
        return wanted.getId();
    }

    /** Places a card of the given type from the building deck/market directly into a tableau. */
    public static BuildingCard placeDirect(GameState state, Player p, BuildingType type) {
        if (type == BuildingType.METROPOLIS) {
            Metropolis m = state.getMetropolisSupply().get(0);
            state.removeFromMetropolisSupply(m);
            m.placeInto(p.getTableau(), firstSite(p, BuildingType.CITY));
            return m;
        }
        BuildingCard card = state.getBuildingDeck().getCards().stream()
                .filter(c -> c.getType() == type).findFirst().orElse(null);
        if (card != null) {
            state.getBuildingDeck().removeById(card.getId());
        } else {
            card = state.getMarket().stream().filter(c -> c.getType() == type).findFirst().orElseThrow();
            state.removeFromMarket(card);
            MarketRules.refill(state, new Random(1), s -> { });
        }
        String site = type == BuildingType.CITY ? firstSite(p, BuildingType.SETTLEMENT) : null;
        card.placeInto(p.getTableau(), site);
        return card;
    }

    private static String firstSite(Player p, BuildingType top) {
        for (SettlementSite s : p.getTableau().getSites()) {
            if (s.getTop().getType() == top) {
                return s.getId();
            }
        }
        throw new IllegalStateException(p.getName() + " has no visible " + top);
    }
}
