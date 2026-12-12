package edu.cs2001.hearthland.model;

import edu.cs2001.hearthland.logic.CardFactory;
import edu.cs2001.hearthland.logic.powers.ArmyTiebreakPower;
import edu.cs2001.hearthland.logic.powers.KnightMusterPower;
import edu.cs2001.hearthland.logic.powers.RoadSurveyPower;
import edu.cs2001.hearthland.logic.powers.RoadTiebreakPower;
import edu.cs2001.hearthland.logic.powers.StandardMetropolisPower;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies the overridden behaviour of every subclass and every interface implementation. */
class PolymorphismTest {

    private static final MetropolisPower A = new StandardMetropolisPower();

    @Test
    void everyBuildingSubclassOverridesItsOwnBehaviour() {
        List<BuildingCard> cards = List.of(new Road("B-ROAD-01", false), new Settlement("B-SETTLEMENT-01", false),
                new City("B-CITY-01"), new Metropolis("M-1", A), new Knight("B-KNIGHT-01"));
        int[] vp = {0, 1, 2, 3, 0};
        int[] production = {0, 0, 1, 2, 0};
        int[] handLimit = {0, 0, 0, 0, 1};
        for (int i = 0; i < cards.size(); i++) {
            BuildingCard c = cards.get(i); // called through the abstract superclass reference
            assertEquals(vp[i], c.getVictoryPoints(), c.getName());
            assertEquals(production[i], c.getProductionBonus(), c.getName());
            assertEquals(handLimit[i], c.getHandLimitBonus(), c.getName());
            assertEquals(CardCategory.BUILDING, c.getCategory());
        }
        assertSame(FreePlacementRule.INSTANCE, cards.get(0).getBuildRule());
        assertSame(UpgradePlacementRule.ON_SETTLEMENT, cards.get(2).getBuildRule());
        assertSame(UpgradePlacementRule.ON_CITY, cards.get(3).getBuildRule());
    }

    @Test
    void placeIntoPutsEachCardInTheRightPartOfTheTableau() {
        Tableau t = new Tableau();
        BuildingCard settlement = new Settlement("S-SETTLEMENT-2", true);
        BuildingCard city = new City("B-CITY-02");
        BuildingCard metro = new Metropolis("M-2", A);
        new Road("S-ROAD-2", true).placeInto(t, null);
        settlement.placeInto(t, null);
        city.placeInto(t, "S-SETTLEMENT-2");
        metro.placeInto(t, "S-SETTLEMENT-2");
        new Knight("B-KNIGHT-02").placeInto(t, null);
        assertEquals(1, t.getRoadCount());
        assertEquals(1, t.getKnightCount());
        assertEquals(List.of(settlement, city, metro), t.getSites().get(0).getStack());
        assertEquals(3, t.getBuildingPoints(), "only the visible top card scores");
        assertEquals(2, t.getProductionBonus(), "the covered City no longer produces");
        assertThrows(IllegalStateException.class, () -> new City("B-CITY-03").placeInto(t, "S-SETTLEMENT-2"));
    }

    @Test
    void buildRuleImplementationsDifferInBehaviour() throws GameRuleException {
        Tableau t = new Tableau();
        assertTrue(UpgradePlacementRule.ON_SETTLEMENT.needsTargetSite());
        assertFalse(FreePlacementRule.INSTANCE.needsTargetSite());
        assertEquals(null, FreePlacementRule.INSTANCE.resolveTarget(t, null));
        GameRuleException e = assertThrows(GameRuleException.class,
                () -> UpgradePlacementRule.ON_SETTLEMENT.resolveTarget(t, null));
        assertTrue(e.getMessage().contains("visible Settlement"));
        new Settlement("S-SETTLEMENT-3", true).placeInto(t, null);
        assertEquals("S-SETTLEMENT-3", UpgradePlacementRule.ON_SETTLEMENT.resolveTarget(t, null));
        new Settlement("B-SETTLEMENT-04", false).placeInto(t, null);
        assertThrows(GameRuleException.class, () -> UpgradePlacementRule.ON_SETTLEMENT.resolveTarget(t, null),
                "two possible sites: the player must choose");
        assertEquals("B-SETTLEMENT-04", UpgradePlacementRule.ON_SETTLEMENT.resolveTarget(t, "B-SETTLEMENT-04"));
        assertThrows(GameRuleException.class, () -> UpgradePlacementRule.ON_CITY.resolveTarget(t, "B-SETTLEMENT-04"));
    }

    @Test
    void metropolisPowersImplementTheirSide() {
        List<MetropolisPower> sideB = List.of(new RoadSurveyPower(), new RoadTiebreakPower(),
                new KnightMusterPower(), new ArmyTiebreakPower());
        assertEquals(MetropolisSide.A, A.getSide());
        assertEquals(2, A.getProductionBonus());
        for (MetropolisPower p : sideB) {
            assertEquals(MetropolisSide.B, p.getSide());
            assertEquals(1, p.getProductionBonus());
            assertTrue(p.getRulesText().endsWith("draw 1 extra resource card."));
        }
        assertEquals(Optional.of(Award.LONGEST_ROAD), sideB.get(1).getTiebreakAward());
        assertEquals(Optional.of(Award.LARGEST_ARMY), sideB.get(3).getTiebreakAward());
        assertEquals(Optional.empty(), sideB.get(0).getTiebreakAward());
        Set<String> titles = sideB.stream().map(MetropolisPower::getTitle).collect(Collectors.toSet());
        assertEquals(4, titles.size(), "four different B sides");
    }

    @Test
    void cardSetHasTheOfficialComposition() {
        CardFactory.CardSet set = CardFactory.createCardSet(MetropolisSide.B);
        assertEquals(61, set.resources().size());
        assertEquals(34, set.buildingDeck().size());
        assertEquals(4, set.metropolises().size());
        assertEquals(7, set.events().size());
        assertEquals(114, set.size(), "120 cards minus 2 special-point cards (Award) and 4 rule-summary cards");
        assertEquals(114, set.byId().size(), "all ids unique");
        assertEquals(3, set.events().stream().filter(e -> e.getName().equals("Robber")).count());
        assertInstanceOf(RoadSurveyPower.class, set.metropolises().get(0).getPower());
    }
}
