package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.logic.effects.AbundanceEffect;
import edu.cs2001.hearthland.logic.effects.CharityEffect;
import edu.cs2001.hearthland.logic.effects.HarvestFestivalEffect;
import edu.cs2001.hearthland.logic.effects.NewYearEffect;
import edu.cs2001.hearthland.logic.effects.RobberEffect;
import edu.cs2001.hearthland.model.Award;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.CharityGift;
import edu.cs2001.hearthland.model.EventCard;
import edu.cs2001.hearthland.model.EventEffect;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.ResourceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Each event effect is resolved through the EventEffect interface. */
class EventEffectTest {

    private GameState s;
    private ScriptedAgent agent;
    private GameEngine engine;
    private Player p1;
    private Player p2;
    private Player p3;

    @BeforeEach
    void setUp() {
        s = TestFixtures.newState(3, MetropolisSide.A, 40);
        TestFixtures.startActionPhaseWithEmptyHands(s);
        agent = new ScriptedAgent();
        engine = TestFixtures.engine(s, agent);
        p1 = s.getPlayers().get(0);
        p2 = s.getPlayers().get(1);
        p3 = s.getPlayers().get(2);
    }

    private void resolve(EventEffect effect) {
        effect.resolve(engine);
        assertTrue(StateValidator.validate(s).isEmpty(), StateValidator.validate(s).toString());
    }

    @Test
    void robberUsesSevenPlusKnightsAndHalvesRoundingDown() {
        // rulebook example: 2 knights -> safe with 8 (and 9), 10 cards -> discard 5
        TestFixtures.placeDirect(s, p1, BuildingType.KNIGHT);
        TestFixtures.placeDirect(s, p1, BuildingType.KNIGHT);
        engine.updateAwards();
        TestFixtures.give(s, p1, ResourceBundle.of(ResourceType.WOOL, 9));
        TestFixtures.give(s, p2, ResourceBundle.of(ResourceType.ORE, 7));
        TestFixtures.give(s, p3, ResourceBundle.of(ResourceType.GRAIN, 6, ResourceType.BRICK, 3));
        resolve(new RobberEffect());
        assertEquals(9, p1.getHandSize(), "limit 9 with two knights");
        assertEquals(7, p2.getHandSize(), "7 cards are safe");
        assertEquals(5, p3.getHandSize(), "9 cards -> discard 4 (rounded down)");
        assertEquals(List.of("discard:Cem:4"), agent.calls);
        TestFixtures.give(s, p1, ResourceBundle.of(ResourceType.WOOL, 1));
        resolve(new RobberEffect());
        assertEquals(5, p1.getHandSize(), "10 cards with limit 9 -> discard 5");
    }

    @Test
    void invalidDiscardChoiceFallsBackToAutomaticChoice() {
        TestFixtures.give(s, p2, ResourceBundle.of(ResourceType.ORE, 8));
        agent.discards = p -> ResourceBundle.of(ResourceType.WOOL, 4); // does not own wool
        resolve(new RobberEffect());
        assertEquals(4, p2.getHandSize());
        assertTrue(s.getLog().stream().anyMatch(l -> l.contains("invalid discard choice")));
    }

    @Test
    void charityTopPlayersGiveToLowerPlayers() {
        TestFixtures.placeDirect(s, p2, BuildingType.SETTLEMENT); // p2 has 2 VP, others 1
        TestFixtures.give(s, p2, ResourceBundle.of(ResourceType.ORE, 2));
        agent.gifts = p -> new CharityGift(ResourceType.ORE, p3.getId());
        resolve(new CharityEffect());
        assertEquals(1, p2.getHandSize());
        assertEquals(ResourceBundle.of(ResourceType.ORE, 1), p3.getResources());
        assertEquals(List.of("charity:Bora:2"), agent.calls);
    }

    @Test
    void charityDoesNothingWhenEveryoneIsTied() {
        TestFixtures.give(s, p1, ResourceBundle.of(ResourceType.ORE, 2));
        resolve(new CharityEffect());
        assertEquals(2, p1.getHandSize());
        assertTrue(agent.calls.isEmpty());
    }

    @Test
    void abundanceSkipsHoldersOfSpecialCards() {
        TestFixtures.placeDirect(s, p1, BuildingType.KNIGHT);
        TestFixtures.placeDirect(s, p1, BuildingType.KNIGHT);
        engine.updateAwards();
        assertTrue(s.holdsAward(p1, Award.LARGEST_ARMY));
        resolve(new AbundanceEffect());
        assertEquals(0, p1.getHandSize());
        assertEquals(2, p2.getHandSize());
        assertEquals(2, p3.getHandSize());
    }

    @Test
    void harvestFestivalCountsOnlyVisibleSettlements() {
        TestFixtures.placeDirect(s, p1, BuildingType.SETTLEMENT);
        TestFixtures.placeDirect(s, p1, BuildingType.SETTLEMENT);
        TestFixtures.placeDirect(s, p2, BuildingType.CITY); // covers p2's only settlement
        resolve(new HarvestFestivalEffect());
        assertEquals(3, p1.getHandSize());
        assertEquals(0, p2.getHandSize());
        assertEquals(1, p3.getHandSize());
    }

    @Test
    void newYearGivesOneCardAndReshufflesAllEvents() {
        EventCard first = s.getEventDeck().draw();
        EventCard second = s.getEventDeck().draw();
        s.getEventDiscard().addToBottom(first);
        s.getEventDiscard().addToBottom(second);
        resolve(new NewYearEffect());
        assertEquals(CardFactory.createCardSet(MetropolisSide.A).events().size(), s.getEventDeck().size(),
                "all event cards are back in the deck");
        assertEquals(0, s.getEventDiscard().size());
        for (Player p : s.getPlayers()) {
            assertEquals(1, p.getHandSize());
        }
    }
}
