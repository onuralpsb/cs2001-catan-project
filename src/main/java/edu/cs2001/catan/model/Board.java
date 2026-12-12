package edu.cs2001.catan.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

/**
 * The island: 19 land tiles in a hexagon of radius 2, their 54 vertices and 72 edges, nine
 * harbors and the robber. It also records which settlement, city or road occupies each place.
 *
 * <p>The topology (which vertices and edges belong to which tile) is the same for every game
 * and is computed once from the hexagon coordinates; only terrains, number tokens, harbor types
 * and the robber position differ between boards.
 */
public final class Board {

    public static final int TILE_COUNT = 19;
    public static final int VERTEX_COUNT = 54;
    public static final int EDGE_COUNT = 72;
    public static final int HARBOR_COUNT = 9;
    /** Number tokens on the 18 productive tiles. */
    public static final List<Integer> NUMBER_TOKENS = List.of(2, 3, 3, 4, 4, 5, 5, 6, 6, 8, 8, 9, 9, 10, 10, 11, 11, 12);
    /** Harbor types: four generic 3:1 harbors ({@code null}) and one 2:1 harbor per resource. */
    public static final List<ResourceType> HARBOR_TYPES;
    /** Positions of the 30 coastal edges (in ring order) that carry a harbor. */
    private static final int[] HARBOR_RING_POSITIONS = {0, 3, 7, 10, 13, 17, 20, 23, 27};

    static {
        List<ResourceType> types = new ArrayList<>(Collections.nCopies(4, null));
        types.addAll(List.of(ResourceType.values()));
        HARBOR_TYPES = Collections.unmodifiableList(types);
    }

    private final List<HexTile> tiles;
    private final List<Harbor> harbors;
    private int robberHexId;
    private final Map<Integer, Building> vertexBuildings = new HashMap<>();
    private final Map<Integer, Road> roads = new HashMap<>();

    /**
     * Creates a board.
     *
     * @param terrains    terrain of each tile, in tile-id order (19 values)
     * @param numbers     number token of each tile in tile-id order, 0 for the badlands
     * @param harborTypes resource of each harbor in harbor order (9 values, {@code null} = 3:1)
     * @param robberHexId tile where the robber stands
     */
    public Board(List<Terrain> terrains, List<Integer> numbers, List<ResourceType> harborTypes, int robberHexId) {
        Geometry g = Geometry.INSTANCE;
        if (terrains.size() != TILE_COUNT || numbers.size() != TILE_COUNT) {
            throw new IllegalArgumentException("A board needs exactly " + TILE_COUNT + " tiles");
        }
        if (harborTypes.size() != HARBOR_COUNT) {
            throw new IllegalArgumentException("A board needs exactly " + HARBOR_COUNT + " harbors");
        }
        List<HexTile> t = new ArrayList<>();
        for (int i = 0; i < TILE_COUNT; i++) {
            t.add(new HexTile(i, g.hexQ[i], g.hexR[i], terrains.get(i), numbers.get(i), g.hexVertices.get(i)));
        }
        this.tiles = List.copyOf(t);
        List<Harbor> h = new ArrayList<>();
        for (int i = 0; i < HARBOR_COUNT; i++) {
            h.add(new Harbor(g.harborEdges.get(i), harborTypes.get(i)));
        }
        this.harbors = List.copyOf(h);
        setRobberHexId(robberHexId);
    }

    // =============================================================================
    // Topology
    // =============================================================================

    public List<HexTile> getTiles() {
        return tiles;
    }

    public HexTile getTile(int id) {
        checkIndex(id, TILE_COUNT, "tile");
        return tiles.get(id);
    }

    public List<Vertex> getVertices() {
        return Geometry.INSTANCE.vertices;
    }

    public Vertex getVertex(int id) {
        checkIndex(id, VERTEX_COUNT, "vertex");
        return Geometry.INSTANCE.vertices.get(id);
    }

    public List<Edge> getEdges() {
        return Geometry.INSTANCE.edges;
    }

    public Edge getEdge(int id) {
        checkIndex(id, EDGE_COUNT, "edge");
        return Geometry.INSTANCE.edges.get(id);
    }

    public static boolean isVertexId(int id) {
        return id >= 0 && id < VERTEX_COUNT;
    }

    public static boolean isEdgeId(int id) {
        return id >= 0 && id < EDGE_COUNT;
    }

    public static boolean isTileId(int id) {
        return id >= 0 && id < TILE_COUNT;
    }

    /** Tile ids that share an edge with {@code tileId}. */
    public List<Integer> getNeighbourTiles(int tileId) {
        checkIndex(tileId, TILE_COUNT, "tile");
        return Geometry.INSTANCE.hexNeighbours.get(tileId);
    }

    /** Axial coordinates (q, r) of each tile, in tile-id order. */
    public static int[][] tileCoordinates() {
        Geometry g = Geometry.INSTANCE;
        int[][] c = new int[TILE_COUNT][];
        for (int i = 0; i < TILE_COUNT; i++) {
            c[i] = new int[]{g.hexQ[i], g.hexR[i]};
        }
        return c;
    }

    private static void checkIndex(int id, int size, String what) {
        if (id < 0 || id >= size) {
            throw new IllegalArgumentException("No " + what + " with id " + id);
        }
    }

    // =============================================================================
    // Harbors and the robber
    // =============================================================================

    public List<Harbor> getHarbors() {
        return harbors;
    }

    /** Harbors whose edge touches {@code vertexId}. */
    public List<Harbor> getHarborsAt(int vertexId) {
        List<Harbor> result = new ArrayList<>();
        for (Harbor h : harbors) {
            if (getEdge(h.edgeId()).touches(vertexId)) {
                result.add(h);
            }
        }
        return result;
    }

    /** Best bank rate for giving away {@code type}: 2, 3 or 4. */
    public int bankRate(Player player, ResourceType type) {
        int best = 4;
        for (Building b : getBuildingsOf(player)) {
            for (Harbor h : getHarborsAt(b.getLocation())) {
                best = Math.min(best, h.rateFor(type));
            }
        }
        return best;
    }

    public int getRobberHexId() {
        return robberHexId;
    }

    public void setRobberHexId(int hexId) {
        checkIndex(hexId, TILE_COUNT, "tile");
        this.robberHexId = hexId;
    }

    // =============================================================================
    // Pieces on the board
    // =============================================================================

    /** The settlement or city on a vertex. */
    public Optional<Building> getBuildingAt(int vertexId) {
        checkIndex(vertexId, VERTEX_COUNT, "vertex");
        return Optional.ofNullable(vertexBuildings.get(vertexId));
    }

    public Optional<Road> getRoadAt(int edgeId) {
        checkIndex(edgeId, EDGE_COUNT, "edge");
        return Optional.ofNullable(roads.get(edgeId));
    }

    /** All settlements and cities, ordered by vertex id. */
    public List<Building> getBuildings() {
        List<Building> list = new ArrayList<>(vertexBuildings.values());
        list.sort(Comparator.comparingInt(Building::getLocation));
        return list;
    }

    /** All roads, ordered by edge id. */
    public List<Road> getRoads() {
        List<Road> list = new ArrayList<>(roads.values());
        list.sort(Comparator.comparingInt(Building::getLocation));
        return list;
    }

    public List<Building> getBuildingsOf(Player player) {
        return getBuildings().stream().filter(b -> b.getOwner() == player).toList();
    }

    public List<Road> getRoadsOf(Player player) {
        return getRoads().stream().filter(r -> r.getOwner() == player).toList();
    }

    /** Number of pieces of {@code type} that {@code player} has on the board. */
    public int count(Player player, BuildingType type) {
        Collection<? extends Building> pool = type == BuildingType.ROAD ? roads.values() : vertexBuildings.values();
        int n = 0;
        for (Building b : pool) {
            if (b.getOwner() == player && b.getType() == type) {
                n++;
            }
        }
        return n;
    }

    /**
     * Puts a piece on the board. A city replaces the settlement on its vertex. Callers check
     * the placement rules first; this method only refuses impossible states.
     */
    public void place(Building building) {
        int loc = building.getLocation();
        if (building.isOnEdge()) {
            checkIndex(loc, EDGE_COUNT, "edge");
            if (roads.containsKey(loc)) {
                throw new IllegalStateException("Edge " + loc + " already has a road");
            }
            roads.put(loc, (Road) building);
            return;
        }
        checkIndex(loc, VERTEX_COUNT, "vertex");
        Building existing = vertexBuildings.get(loc);
        if (existing != null && !(building.getType() == BuildingType.CITY
                && existing.getType() == BuildingType.SETTLEMENT && existing.getOwner() == building.getOwner())) {
            throw new IllegalStateException("Vertex " + loc + " is already occupied");
        }
        vertexBuildings.put(loc, building);
    }

    /** Tiles adjacent to a vertex that produce on {@code number} and are not blocked by the robber. */
    public List<HexTile> producingTilesAt(int vertexId, int number) {
        List<HexTile> result = new ArrayList<>();
        for (int hexId : getVertex(vertexId).getHexIds()) {
            HexTile t = tiles.get(hexId);
            if (t.getNumber() == number && hexId != robberHexId) {
                result.add(t);
            }
        }
        return result;
    }

    /** Owners of buildings on the corners of a tile, in vertex order, without duplicates. */
    public List<Player> ownersAround(int hexId) {
        List<Player> owners = new ArrayList<>();
        for (int v : getTile(hexId).getVertexIds()) {
            Building b = vertexBuildings.get(v);
            if (b != null && !owners.contains(b.getOwner())) {
                owners.add(b.getOwner());
            }
        }
        return owners;
    }

    /** Terrain counts, for validation. */
    public Map<Terrain, Integer> terrainCounts() {
        Map<Terrain, Integer> m = new EnumMap<>(Terrain.class);
        for (HexTile t : tiles) {
            m.merge(t.getTerrain(), 1, Integer::sum);
        }
        return m;
    }

    // =============================================================================
    // Geometry (computed once)
    // =============================================================================

    /** Pointy-top hexagon grid of radius 2; ids are assigned in reading order (top to bottom, left to right). */
    private static final class Geometry {

        static final Geometry INSTANCE = new Geometry();

        final int[] hexQ = new int[TILE_COUNT];
        final int[] hexR = new int[TILE_COUNT];
        final List<List<Integer>> hexVertices = new ArrayList<>();
        final List<List<Integer>> hexNeighbours = new ArrayList<>();
        final List<Vertex> vertices;
        final List<Edge> edges;
        final List<Integer> harborEdges;

        private Geometry() {
            int i = 0;
            for (int r = -2; r <= 2; r++) {
                for (int q = Math.max(-2, -r - 2); q <= Math.min(2, -r + 2); q++) {
                    hexQ[i] = q;
                    hexR[i] = r;
                    i++;
                }
            }
            // corner positions; equal corners of neighbouring tiles get the same key
            Map<String, double[]> cornerPos = new LinkedHashMap<>();
            String[][] hexCornerKeys = new String[TILE_COUNT][6];
            for (int h = 0; h < TILE_COUNT; h++) {
                double cx = Math.sqrt(3) * (hexQ[h] + hexR[h] / 2.0);
                double cy = 1.5 * hexR[h];
                for (int c = 0; c < 6; c++) {
                    double angle = Math.toRadians(60 * c - 90);
                    double x = cx + Math.cos(angle);
                    double y = cy + Math.sin(angle);
                    String key = Math.round(x * 1000) + ":" + Math.round(y * 1000);
                    cornerPos.putIfAbsent(key, new double[]{x, y});
                    hexCornerKeys[h][c] = key;
                }
            }
            List<String> vertexKeys = new ArrayList<>(cornerPos.keySet());
            vertexKeys.sort(Comparator.<String>comparingLong(k -> Math.round(cornerPos.get(k)[1] * 1000))
                    .thenComparingLong(k -> Math.round(cornerPos.get(k)[0] * 1000)));
            Map<String, Integer> vertexId = new HashMap<>();
            for (int v = 0; v < vertexKeys.size(); v++) {
                vertexId.put(vertexKeys.get(v), v);
            }
            if (vertexKeys.size() != VERTEX_COUNT) {
                throw new IllegalStateException("Expected " + VERTEX_COUNT + " vertices, got " + vertexKeys.size());
            }
            // edges between consecutive corners
            Map<String, int[]> edgeEnds = new LinkedHashMap<>();
            Map<String, List<Integer>> edgeHexes = new HashMap<>();
            for (int h = 0; h < TILE_COUNT; h++) {
                List<Integer> corners = new ArrayList<>();
                for (int c = 0; c < 6; c++) {
                    corners.add(vertexId.get(hexCornerKeys[h][c]));
                }
                hexVertices.add(List.copyOf(corners));
                for (int c = 0; c < 6; c++) {
                    int a = corners.get(c);
                    int b = corners.get((c + 1) % 6);
                    String key = Math.min(a, b) + "-" + Math.max(a, b);
                    edgeEnds.putIfAbsent(key, new int[]{a, b});
                    edgeHexes.computeIfAbsent(key, k -> new ArrayList<>()).add(h);
                }
            }
            List<String> edgeKeys = new ArrayList<>(edgeEnds.keySet());
            edgeKeys.sort(Comparator.<String>comparingLong(k -> Math.round(midY(cornerPos, vertexKeys, edgeEnds.get(k)) * 1000))
                    .thenComparingLong(k -> Math.round(midX(cornerPos, vertexKeys, edgeEnds.get(k)) * 1000)));
            if (edgeKeys.size() != EDGE_COUNT) {
                throw new IllegalStateException("Expected " + EDGE_COUNT + " edges, got " + edgeKeys.size());
            }
            List<Edge> e = new ArrayList<>();
            for (int id = 0; id < edgeKeys.size(); id++) {
                int[] ends = edgeEnds.get(edgeKeys.get(id));
                e.add(new Edge(id, ends[0], ends[1], edgeHexes.get(edgeKeys.get(id))));
            }
            this.edges = List.copyOf(e);
            List<Vertex> v = new ArrayList<>();
            for (int id = 0; id < VERTEX_COUNT; id++) {
                double[] pos = cornerPos.get(vertexKeys.get(id));
                List<Integer> hexes = new ArrayList<>();
                for (int h = 0; h < TILE_COUNT; h++) {
                    if (hexVertices.get(h).contains(id)) {
                        hexes.add(h);
                    }
                }
                List<Integer> vEdges = new ArrayList<>();
                List<Integer> neighbours = new ArrayList<>();
                for (Edge edge : edges) {
                    if (edge.touches(id)) {
                        vEdges.add(edge.getId());
                        neighbours.add(edge.otherEnd(id));
                    }
                }
                v.add(new Vertex(id, pos[0], pos[1], hexes, vEdges, neighbours));
            }
            this.vertices = List.copyOf(v);
            for (int h = 0; h < TILE_COUNT; h++) {
                TreeSet<Integer> n = new TreeSet<>();
                for (Edge edge : edges) {
                    if (edge.getHexIds().contains(h)) {
                        for (int other : edge.getHexIds()) {
                            if (other != h) {
                                n.add(other);
                            }
                        }
                    }
                }
                hexNeighbours.add(List.copyOf(n));
            }
            // coastal edges in ring order (by angle around the centre), then every 3rd or 4th
            List<Edge> coast = new ArrayList<>(edges.stream().filter(Edge::isCoastal).toList());
            coast.sort(Comparator.comparingDouble(edge -> Math.atan2(
                    midY(cornerPos, vertexKeys, new int[]{edge.getVertexA(), edge.getVertexB()}),
                    midX(cornerPos, vertexKeys, new int[]{edge.getVertexA(), edge.getVertexB()}))));
            List<Integer> he = new ArrayList<>();
            for (int pos : HARBOR_RING_POSITIONS) {
                he.add(coast.get(pos).getId());
            }
            this.harborEdges = List.copyOf(he);
        }

        private static double midX(Map<String, double[]> pos, List<String> keys, int[] ends) {
            return (pos.get(keys.get(ends[0]))[0] + pos.get(keys.get(ends[1]))[0]) / 2;
        }

        private static double midY(Map<String, double[]> pos, List<String> keys, int[] ends) {
            return (pos.get(keys.get(ends[0]))[1] + pos.get(keys.get(ends[1]))[1]) / 2;
        }
    }
}
