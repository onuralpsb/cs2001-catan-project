package edu.cs2001.catan.model;

import edu.cs2001.catan.logic.BoardFactory;
import edu.cs2001.catan.logic.MapLayout;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardTest {

    @Test
    void islandHasNineteenTilesFiftyFourVerticesAndSeventyTwoEdges() {
        Board b = BoardFactory.create(MapLayout.STANDARD, new Random(1));
        assertEquals(19, b.getTiles().size());
        assertEquals(54, b.getVertices().size());
        assertEquals(72, b.getEdges().size());
        assertEquals(30, b.getEdges().stream().filter(Edge::isCoastal).count());
        for (Vertex v : b.getVertices()) {
            assertTrue(v.getEdgeIds().size() == 2 || v.getEdgeIds().size() == 3, "vertex " + v.getId());
            assertEquals(v.getEdgeIds().size(), v.getNeighbourIds().size());
        }
        for (HexTile t : b.getTiles()) {
            assertEquals(6, new HashSet<>(t.getVertexIds()).size());
        }
        assertEquals(List.of(4, 5, 8, 10, 13, 14), b.getNeighbourTiles(9), "the centre tile has six neighbours");
    }

    @Test
    void terrainsTokensAndHarborsFollowTheRules() {
        Board b = BoardFactory.create(MapLayout.RANDOM, new Random(5));
        for (Terrain t : Terrain.values()) {
            assertEquals(t.getTileCount(), b.terrainCounts().get(t));
        }
        List<Integer> numbers = new ArrayList<>();
        b.getTiles().forEach(t -> {
            if (t.getNumber() != 0) {
                numbers.add(t.getNumber());
            }
        });
        numbers.sort(null);
        assertEquals(Board.NUMBER_TOKENS, numbers);
        assertEquals(Terrain.BADLANDS, b.getTile(b.getRobberHexId()).getTerrain(), "the robber starts on the badlands");
        assertEquals(9, b.getHarbors().size());
        assertEquals(4, b.getHarbors().stream().filter(Harbor::isGeneric).count());
        Set<Integer> harborVertices = new HashSet<>();
        for (Harbor h : b.getHarbors()) {
            Edge e = b.getEdge(h.edgeId());
            assertTrue(e.isCoastal());
            assertTrue(harborVertices.add(e.getVertexA()) && harborVertices.add(e.getVertexB()), "harbors must not share a vertex");
        }
    }

    @Test
    void standardMapIsAlwaysTheSameAndRandomMapsDiffer() {
        Board a = BoardFactory.create(MapLayout.STANDARD, new Random(1));
        Board b = BoardFactory.create(MapLayout.STANDARD, new Random(99));
        Board c = BoardFactory.create(MapLayout.RANDOM, new Random(99));
        assertEquals(describe(a), describe(b));
        assertNotEquals(describe(a), describe(c));
        assertEquals(describe(c), describe(BoardFactory.create(MapLayout.RANDOM, new Random(99))), "same seed, same map");
    }

    @Test
    void redNumbersAreNeverNeighboursOnRandomMaps() {
        for (int seed = 0; seed < 60; seed++) {
            Board b = BoardFactory.create(MapLayout.RANDOM, new Random(seed));
            for (HexTile t : b.getTiles()) {
                if (t.getNumber() == 6 || t.getNumber() == 8) {
                    for (int n : b.getNeighbourTiles(t.getId())) {
                        int other = b.getTile(n).getNumber();
                        assertFalse(other == 6 || other == 8, "seed " + seed + ": tiles " + t.getId() + " and " + n);
                    }
                }
            }
        }
    }

    private static String describe(Board b) {
        StringBuilder sb = new StringBuilder();
        b.getTiles().forEach(t -> sb.append(t).append(';'));
        b.getHarbors().forEach(h -> sb.append(h.label()).append(';'));
        return sb.toString();
    }
}
