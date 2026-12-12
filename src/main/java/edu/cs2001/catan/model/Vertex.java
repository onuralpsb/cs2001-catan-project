package edu.cs2001.catan.model;

import java.util.List;

/**
 * An intersection where up to three tiles meet; settlements and cities are built here.
 * {@code x} and {@code y} are the drawing position in units of the hexagon radius.
 */
public final class Vertex {

    private final int id;
    private final double x;
    private final double y;
    private final List<Integer> hexIds;
    private final List<Integer> edgeIds;
    private final List<Integer> neighbourIds;

    Vertex(int id, double x, double y, List<Integer> hexIds, List<Integer> edgeIds, List<Integer> neighbourIds) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.hexIds = List.copyOf(hexIds);
        this.edgeIds = List.copyOf(edgeIds);
        this.neighbourIds = List.copyOf(neighbourIds);
    }

    public int getId() {
        return id;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public List<Integer> getHexIds() {
        return hexIds;
    }

    public List<Integer> getEdgeIds() {
        return edgeIds;
    }

    /** Vertices one edge away (used by the distance rule). */
    public List<Integer> getNeighbourIds() {
        return neighbourIds;
    }
}
