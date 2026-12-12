package edu.cs2001.catan.logic;

import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.Terrain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Creates boards: the fixed standard map or a shuffled random map. */
public final class BoardFactory {

    /** Seed of the standard map, so that it is identical in every game. */
    static final long STANDARD_SEED = 2001L;

    private BoardFactory() {
    }

    public static Board create(MapLayout layout, Random random) {
        return shuffled(layout == MapLayout.STANDARD ? new Random(STANDARD_SEED) : random);
    }

    /**
     * Shuffles terrains, number tokens and harbor types. Token layouts in which two red
     * numbers (6 or 8) are neighbours are drawn again. The robber starts on the badlands.
     */
    static Board shuffled(Random random) {
        List<Terrain> terrains = new ArrayList<>();
        for (Terrain t : Terrain.values()) {
            terrains.addAll(Collections.nCopies(t.getTileCount(), t));
        }
        Collections.shuffle(terrains, random);
        List<ResourceType> harbors = new ArrayList<>(Board.HARBOR_TYPES);
        Collections.shuffle(harbors, random);
        int badlands = terrains.indexOf(Terrain.BADLANDS);
        // topology is the same for every board, so a probe board tells us the neighbours
        Board probe = new Board(terrains, numbersFor(terrains, Board.NUMBER_TOKENS), harbors, badlands);
        List<Integer> tokens = new ArrayList<>(Board.NUMBER_TOKENS);
        List<Integer> numbers;
        do {
            Collections.shuffle(tokens, random);
            numbers = numbersFor(terrains, tokens);
        } while (redNumbersTouch(probe, numbers));
        return new Board(terrains, numbers, harbors, badlands);
    }

    private static List<Integer> numbersFor(List<Terrain> terrains, List<Integer> tokens) {
        List<Integer> numbers = new ArrayList<>();
        int next = 0;
        for (Terrain t : terrains) {
            numbers.add(t.isProductive() ? tokens.get(next++) : 0);
        }
        return numbers;
    }

    static boolean redNumbersTouch(Board topology, List<Integer> numbers) {
        for (int i = 0; i < numbers.size(); i++) {
            if (!isRed(numbers.get(i))) {
                continue;
            }
            for (int n : topology.getNeighbourTiles(i)) {
                if (isRed(numbers.get(n))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isRed(int number) {
        return number == 6 || number == 8;
    }
}
