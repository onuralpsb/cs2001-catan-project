package edu.cs2001.catan.model;

import java.util.List;

/**
 * One land tile. Position is given in axial coordinates (q, r) of a pointy-top hexagon grid
 * centred on (0, 0). The number token is 0 for the badlands.
 */
public final class HexTile {

    private final int id;
    private final int q;
    private final int r;
    private final Terrain terrain;
    private final int number;
    private final List<Integer> vertexIds;

    HexTile(int id, int q, int r, Terrain terrain, int number, List<Integer> vertexIds) {
        if (terrain.isProductive() == (number == 0)) {
            throw new IllegalArgumentException("Tile " + id + ": a productive tile needs a number token, the badlands none");
        }
        if (number != 0 && (number < 2 || number > 12 || number == 7)) {
            throw new IllegalArgumentException("Tile " + id + ": invalid number token " + number);
        }
        this.id = id;
        this.q = q;
        this.r = r;
        this.terrain = terrain;
        this.number = number;
        this.vertexIds = List.copyOf(vertexIds);
    }

    public int getId() {
        return id;
    }

    public int getQ() {
        return q;
    }

    public int getR() {
        return r;
    }

    public Terrain getTerrain() {
        return terrain;
    }

    public int getNumber() {
        return number;
    }

    /** The six corners, clockwise from the top. */
    public List<Integer> getVertexIds() {
        return vertexIds;
    }

    /** Number of dice combinations (out of 36) that roll this tile's number. */
    public int getPips() {
        return number == 0 ? 0 : 6 - Math.abs(7 - number);
    }

    @Override
    public String toString() {
        return terrain + (number == 0 ? "" : " " + number);
    }
}
