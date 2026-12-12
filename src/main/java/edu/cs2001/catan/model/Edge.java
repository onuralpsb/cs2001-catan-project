package edu.cs2001.catan.model;

import java.util.List;

/** A path between two vertices; roads are built here. */
public final class Edge {

    private final int id;
    private final int vertexA;
    private final int vertexB;
    private final List<Integer> hexIds;

    Edge(int id, int vertexA, int vertexB, List<Integer> hexIds) {
        this.id = id;
        this.vertexA = Math.min(vertexA, vertexB);
        this.vertexB = Math.max(vertexA, vertexB);
        this.hexIds = List.copyOf(hexIds);
    }

    public int getId() {
        return id;
    }

    public int getVertexA() {
        return vertexA;
    }

    public int getVertexB() {
        return vertexB;
    }

    public boolean touches(int vertexId) {
        return vertexA == vertexId || vertexB == vertexId;
    }

    /** The end of this edge that is not {@code vertexId}. */
    public int otherEnd(int vertexId) {
        if (vertexId == vertexA) {
            return vertexB;
        }
        if (vertexId == vertexB) {
            return vertexA;
        }
        throw new IllegalArgumentException("Vertex " + vertexId + " is not an end of edge " + id);
    }

    /** True for the 30 edges on the coast (they border only one land tile). */
    public boolean isCoastal() {
        return hexIds.size() == 1;
    }

    public List<Integer> getHexIds() {
        return hexIds;
    }
}
