package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.logic.effects.AbundanceEffect;
import edu.cs2001.hearthland.logic.effects.CharityEffect;
import edu.cs2001.hearthland.logic.effects.HarvestFestivalEffect;
import edu.cs2001.hearthland.logic.effects.NewYearEffect;
import edu.cs2001.hearthland.logic.effects.RobberEffect;
import edu.cs2001.hearthland.logic.powers.ArmyTiebreakPower;
import edu.cs2001.hearthland.logic.powers.KnightMusterPower;
import edu.cs2001.hearthland.logic.powers.RoadSurveyPower;
import edu.cs2001.hearthland.logic.powers.RoadTiebreakPower;
import edu.cs2001.hearthland.logic.powers.StandardMetropolisPower;
import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.Card;
import edu.cs2001.hearthland.model.City;
import edu.cs2001.hearthland.model.EventCard;
import edu.cs2001.hearthland.model.Knight;
import edu.cs2001.hearthland.model.Metropolis;
import edu.cs2001.hearthland.model.MetropolisPower;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.ResourceCard;
import edu.cs2001.hearthland.model.ResourceType;
import edu.cs2001.hearthland.model.Road;
import edu.cs2001.hearthland.model.Settlement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Creates the 114 playable cards of the 120-card box with stable identifiers:
 * 61 resources, 8 starting cards, 34 building cards, 4 metropolises and 7 events.
 * The 2 special-point cards are modelled by {@link edu.cs2001.hearthland.model.Award};
 * the 4 rule-summary cards are replaced by the in-app rules and the Details panel.
 * The same ids are used by the save-file format.
 */
public final class CardFactory {

    /** The starting settlement that marks the first player. */
    public static final String FIRST_PLAYER_SETTLEMENT_ID = "S-SETTLEMENT-1";

    public static final int ROAD_CARDS = 10;
    public static final int SETTLEMENT_CARDS = 11;
    public static final int CITY_CARDS = 5;
    public static final int KNIGHT_CARDS = 8;
    public static final int STARTING_PAIRS = 4;
    public static final int METROPOLIS_CARDS = 4;
    public static final int ROBBER_CARDS = 3;

    private CardFactory() {
    }

    /** Every card of one game, grouped as in the box. */
    public record CardSet(List<ResourceCard> resources,
                          List<Settlement> startingSettlements,
                          List<Road> startingRoads,
                          List<BuildingCard> buildingDeck,
                          List<Metropolis> metropolises,
                          List<EventCard> events) {

        /** All cards indexed by id (insertion order = box order). */
        public Map<String, Card> byId() {
            Map<String, Card> map = new LinkedHashMap<>();
            List<Card> all = new ArrayList<>();
            all.addAll(resources);
            all.addAll(startingSettlements);
            all.addAll(startingRoads);
            all.addAll(buildingDeck);
            all.addAll(metropolises);
            all.addAll(events);
            for (Card c : all) {
                if (map.put(c.getId(), c) != null) {
                    throw new IllegalStateException("Duplicate card id " + c.getId());
                }
            }
            return Collections.unmodifiableMap(map);
        }

        public int size() {
            return resources.size() + startingSettlements.size() + startingRoads.size()
                    + buildingDeck.size() + metropolises.size() + events.size();
        }
    }

    public static CardSet createCardSet(MetropolisSide side) {
        List<ResourceCard> resources = new ArrayList<>();
        for (ResourceType t : ResourceType.values()) {
            for (int i = 1; i <= t.getCopiesInDeck(); i++) {
                resources.add(new ResourceCard(String.format("R-%s-%02d", t.name(), i), t));
            }
        }

        List<Settlement> startSettlements = new ArrayList<>();
        List<Road> startRoads = new ArrayList<>();
        for (int i = 1; i <= STARTING_PAIRS; i++) {
            startSettlements.add(new Settlement("S-SETTLEMENT-" + i, true));
            startRoads.add(new Road("S-ROAD-" + i, true));
        }

        List<BuildingCard> buildings = new ArrayList<>();
        for (int i = 1; i <= ROAD_CARDS; i++) {
            buildings.add(new Road(String.format("B-ROAD-%02d", i), false));
        }
        for (int i = 1; i <= SETTLEMENT_CARDS; i++) {
            buildings.add(new Settlement(String.format("B-SETTLEMENT-%02d", i), false));
        }
        for (int i = 1; i <= CITY_CARDS; i++) {
            buildings.add(new City(String.format("B-CITY-%02d", i)));
        }
        for (int i = 1; i <= KNIGHT_CARDS; i++) {
            buildings.add(new Knight(String.format("B-KNIGHT-%02d", i)));
        }

        List<Metropolis> metropolises = new ArrayList<>();
        for (int i = 1; i <= METROPOLIS_CARDS; i++) {
            metropolises.add(new Metropolis("M-" + i, metropolisPower(i, side)));
        }

        List<EventCard> events = new ArrayList<>();
        for (int i = 1; i <= ROBBER_CARDS; i++) {
            events.add(new EventCard("E-ROBBER-" + i, new RobberEffect()));
        }
        events.add(new EventCard("E-CHARITY", new CharityEffect()));
        events.add(new EventCard("E-ABUNDANCE", new AbundanceEffect()));
        events.add(new EventCard("E-HARVEST", new HarvestFestivalEffect()));
        events.add(new EventCard("E-NEWYEAR", new NewYearEffect()));

        return new CardSet(List.copyOf(resources), List.copyOf(startSettlements), List.copyOf(startRoads),
                List.copyOf(buildings), List.copyOf(metropolises), List.copyOf(events));
    }

    /**
     * Power printed on metropolis card {@code number} (1..4) for the chosen side.
     * Side A: all identical. Side B: four different powers.
     */
    public static MetropolisPower metropolisPower(int number, MetropolisSide side) {
        if (side == MetropolisSide.A) {
            return new StandardMetropolisPower();
        }
        return switch (number) {
            case 1 -> new RoadSurveyPower();
            case 2 -> new RoadTiebreakPower();
            case 3 -> new KnightMusterPower();
            case 4 -> new ArmyTiebreakPower();
            default -> throw new IllegalArgumentException("Metropolis number must be 1..4");
        };
    }
}
