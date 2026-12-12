package edu.cs2001.hearthland.logic;

import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.GameState;
import edu.cs2001.hearthland.model.MetropolisSide;
import edu.cs2001.hearthland.model.Player;
import edu.cs2001.hearthland.model.PlayerKind;
import edu.cs2001.hearthland.model.TurnPhase;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameSetupTest {

    @Test
    void setupValidationReportsEveryProblem() {
        GameSetup bad = new GameSetup(List.of(new PlayerSpec("Ada", PlayerKind.COMPUTER),
                new PlayerSpec(" ada ", PlayerKind.COMPUTER), new PlayerSpec("", PlayerKind.COMPUTER)),
                MetropolisSide.A, true, null);
        List<String> errors = bad.validate();
        assertTrue(errors.stream().anyMatch(e -> e.contains("already used")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.contains("must not be empty")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.contains("At least one player must be human")), errors.toString());
        GameSetup two = new GameSetup(List.of(new PlayerSpec("A", PlayerKind.HUMAN), new PlayerSpec("B", PlayerKind.HUMAN)),
                MetropolisSide.A, true, null);
        assertTrue(two.validate().get(0).contains("3 or 4 players"));
        assertThrows(IllegalArgumentException.class, () -> GameFactory.newGame(two, new Random(1)));
    }

    @Test
    void fourPlayerSetupFollowsTheRules() {
        GameState s = TestFixtures.newState(4, MetropolisSide.A, 3);
        assertTrue(StateValidator.validate(s).isEmpty(), StateValidator.validate(s).toString());
        assertEquals(TurnPhase.PRODUCTION, s.getPhase());
        assertEquals(1, s.getTurnNumber());
        for (Player p : s.getPlayers()) {
            assertEquals(2, p.getHandSize(), "every player starts with 2 resources");
            assertEquals(1, p.getTableau().getRoadCount());
            assertEquals(1, p.getTableau().getSites().size());
            assertEquals(1, s.getVictoryPoints(p));
        }
        assertEquals(61 - 8, s.getResourceDeck().size());
        assertEquals(5, s.getMarket().size());
        assertEquals(29, s.getBuildingDeck().size());
        assertEquals(4, s.getMetropolisSupply().size());
        assertEquals(CardFactory.createCardSet(MetropolisSide.A).events().size(), s.getEventDeck().size());
        assertTrue(s.getBox().isEmpty());
        String firstSettlement = s.getActivePlayer().getTableau().getSites().get(0).getId();
        assertEquals(CardFactory.FIRST_PLAYER_SETTLEMENT_ID, firstSettlement, "marked settlement starts");
    }

    @Test
    void recommendedFirstMarketAndThreePlayerBox() {
        GameState s = TestFixtures.newState(3, MetropolisSide.A, 9);
        Map<BuildingType, Long> market = s.getMarket().stream()
                .collect(Collectors.groupingBy(BuildingCard::getType, Collectors.counting()));
        assertEquals(Map.of(BuildingType.SETTLEMENT, 2L, BuildingType.KNIGHT, 1L, BuildingType.ROAD, 1L,
                BuildingType.CITY, 1L), market);
        assertEquals(2, s.getBox().size(), "one starting settlement and one starting road stay in the box");
        assertFalse(s.getBox().stream().anyMatch(c -> c.getId().equals(CardFactory.FIRST_PLAYER_SETTLEMENT_ID)));
        assertTrue(StateValidator.validate(s).isEmpty());
    }

    @Test
    void sameSeedGivesTheSameGame() {
        String a = TestFixtures.snapshot(TestFixtures.newState(4, MetropolisSide.B, 123));
        String b = TestFixtures.snapshot(TestFixtures.newState(4, MetropolisSide.B, 123));
        assertEquals(a, b);
    }
}
