package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.DevelopmentCard;
import edu.cs2001.catan.model.DevelopmentCardKind;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Creates a new game from validated setup options. */
public final class GameFactory {

    private GameFactory() {
    }

    /**
     * @throws IllegalArgumentException listing every problem if the setup is invalid
     */
    public static GameState newGame(GameSetup setup, Random random) {
        List<String> errors = setup.validate();
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
        List<Player> players = new ArrayList<>();
        for (int i = 0; i < setup.players().size(); i++) {
            PlayerSpec spec = setup.players().get(i);
            players.add(new Player("P" + (i + 1), spec.name().strip(), spec.kind(), i));
        }
        Board board = BoardFactory.create(setup.layout(), random);
        String map = setup.layout() == MapLayout.STANDARD ? MapLayout.STANDARD.toString()
                : MapLayout.RANDOM + (setup.seed() == null ? "" : " (seed " + setup.seed() + ")");
        GameState state = new GameState(players, board, shuffledDeck(random), map);
        state.addLog("New game on the " + map.toLowerCase() + " with " + players.size() + " players.");
        state.addLog("Setup: each player places a settlement and a road, then again in reverse order.");
        state.addLog(players.get(0).getName() + " places first.");
        return state;
    }

    /** The 25 development cards in random order. */
    public static List<DevelopmentCard> shuffledDeck(Random random) {
        List<DevelopmentCard> deck = new ArrayList<>(allDevelopmentCards());
        Collections.shuffle(deck, random);
        return deck;
    }

    /** One instance of every development card, in kind order. */
    public static List<DevelopmentCard> allDevelopmentCards() {
        List<DevelopmentCard> cards = new ArrayList<>();
        for (DevelopmentCardKind kind : DevelopmentCardKind.values()) {
            for (int i = 1; i <= kind.getCopies(); i++) {
                cards.add(kind.create(i));
            }
        }
        return cards;
    }
}
