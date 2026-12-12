package edu.cs2001.catan.gui;

import edu.cs2001.catan.model.Board;
import edu.cs2001.catan.model.Building;
import edu.cs2001.catan.model.BuildingType;
import edu.cs2001.catan.model.Edge;
import edu.cs2001.catan.model.GameState;
import edu.cs2001.catan.model.Harbor;
import edu.cs2001.catan.model.HexTile;
import edu.cs2001.catan.model.Road;
import edu.cs2001.catan.model.Vertex;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.swing.JPanel;

/**
 * Custom-painted island. Shows tiles, number tokens, harbors, roads, buildings and the robber,
 * highlights the legal targets of the current placement mode and reports clicks on them.
 * The panel never changes the game; it only calls {@link GameCommands#boardClicked}.
 */
final class BoardPanel extends JPanel {

    /** What a click on the board does. */
    enum Mode { NONE, SETTLEMENT, CITY, ROAD, ROBBER }

    /** Half width and half height of the drawing, in hexagon radii (island plus harbors). */
    private static final double EXTENT_X = 5.0;
    private static final double EXTENT_Y = 4.7;

    private final GameCommands commands;
    private GameState state;
    private Mode mode = Mode.NONE;
    private final Set<Integer> targets = new LinkedHashSet<>();
    private int hover = -1;
    private double scale = 1;
    private double originX;
    private double originY;

    BoardPanel(GameCommands commands) {
        this.commands = commands;
        setBackground(Palette.SEA);
        setPreferredSize(new Dimension(760, 700));
        setMinimumSize(new Dimension(420, 380));
        BoardMouseHandler handler = new BoardMouseHandler();
        addMouseListener(handler);
        addMouseMotionListener(handler);
        getAccessibleContext().setAccessibleName("Game board");
    }

    void setView(GameState state, Mode mode, Collection<Integer> legalTargets) {
        this.state = state;
        this.mode = mode;
        targets.clear();
        if (mode != Mode.NONE) {
            targets.addAll(legalTargets);
        }
        if (!targets.contains(hover)) {
            hover = -1;
        }
        repaint();
    }

    Mode getMode() {
        return mode;
    }

    Set<Integer> getTargets() {
        return Set.copyOf(targets);
    }

    /** Simulates a click on a target (automated GUI tests). */
    void clickTarget(int id) {
        if (targets.contains(id)) {
            commands.boardClicked(id);
        }
    }

    // =============================================================================
    // Mouse handling (private inner listener class)
    // =============================================================================

    /** Tracks the hovered target and forwards clicks on legal targets. */
    private final class BoardMouseHandler extends MouseAdapter {
        @Override
        public void mouseMoved(MouseEvent e) {
            int t = targetAt(e.getPoint());
            if (t != hover) {
                hover = t;
                setCursor(java.awt.Cursor.getPredefinedCursor(t >= 0 ? java.awt.Cursor.HAND_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
                repaint();
            }
        }

        @Override
        public void mouseExited(MouseEvent e) {
            hover = -1;
            repaint();
        }

        @Override
        public void mouseClicked(MouseEvent e) {
            int t = targetAt(e.getPoint());
            if (t >= 0) {
                commands.boardClicked(t);
            }
        }
    }

    /** Legal target under the mouse, or -1. */
    int targetAt(Point p) {
        if (state == null || mode == Mode.NONE) {
            return -1;
        }
        updateTransform();
        Board b = state.getBoard();
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int id : targets) {
            double d;
            if (mode == Mode.ROBBER) {
                Point2D c = tileCentre(b.getTile(id));
                d = p.distance(c) / scale;
                if (d > 0.85) {
                    continue;
                }
            } else if (mode == Mode.ROAD) {
                Edge e = b.getEdge(id);
                d = Line2D.ptSegDist(sx(b.getVertex(e.getVertexA())), sy(b.getVertex(e.getVertexA())),
                        sx(b.getVertex(e.getVertexB())), sy(b.getVertex(e.getVertexB())), p.x, p.y) / scale;
                if (d > 0.22) {
                    continue;
                }
            } else {
                Vertex v = b.getVertex(id);
                d = p.distance(sx(v), sy(v)) / scale;
                if (d > 0.3) {
                    continue;
                }
            }
            if (d < bestDistance) {
                best = id;
                bestDistance = d;
            }
        }
        return best;
    }

    // =============================================================================
    // Painting
    // =============================================================================

    private void updateTransform() {
        scale = Math.min(getWidth() / (2 * EXTENT_X), getHeight() / (2 * EXTENT_Y));
        originX = getWidth() / 2.0;
        originY = getHeight() / 2.0;
    }

    private double sx(Vertex v) {
        return originX + v.getX() * scale;
    }

    private double sy(Vertex v) {
        return originY + v.getY() * scale;
    }

    private Point2D tileCentre(HexTile t) {
        double x = Math.sqrt(3) * (t.getQ() + t.getR() / 2.0);
        double y = 1.5 * t.getR();
        return new Point2D.Double(originX + x * scale, originY + y * scale);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (state == null) {
            return;
        }
        updateTransform();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Board b = state.getBoard();
        paintCoast(g2, b);
        for (HexTile t : b.getTiles()) {
            paintTile(g2, b, t);
        }
        for (Harbor h : b.getHarbors()) {
            paintHarbor(g2, b, h);
        }
        for (Road r : b.getRoads()) {
            paintRoad(g2, b, r);
        }
        for (Building building : b.getBuildings()) {
            paintBuilding(g2, b.getVertex(building.getLocation()), building);
        }
        paintRobber(g2, tileCentre(b.getTile(b.getRobberHexId())));
        paintTargets(g2, b);
        g2.dispose();
    }

    private Path2D hexPath(Board b, HexTile t, double grow) {
        Point2D c = tileCentre(t);
        Path2D path = new Path2D.Double();
        boolean first = true;
        for (int vid : t.getVertexIds()) {
            Vertex v = b.getVertex(vid);
            double x = c.getX() + (sx(v) - c.getX()) * grow;
            double y = c.getY() + (sy(v) - c.getY()) * grow;
            if (first) {
                path.moveTo(x, y);
                first = false;
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        return path;
    }

    private void paintCoast(Graphics2D g2, Board b) {
        g2.setColor(Palette.SAND);
        for (HexTile t : b.getTiles()) {
            g2.fill(hexPath(b, t, 1.12));
        }
    }

    private void paintTile(Graphics2D g2, Board b, HexTile t) {
        Path2D hex = hexPath(b, t, 0.97);
        Color base = Palette.of(t.getTerrain());
        g2.setColor(base);
        g2.fill(hex);
        g2.setColor(base.darker());
        g2.setStroke(new BasicStroke((float) Math.max(1, scale * 0.04)));
        g2.draw(hex);
        Point2D c = tileCentre(t);
        g2.setFont(Palette.SMALL.deriveFont((float) Math.max(9, scale * 0.17)));
        g2.setColor(Palette.textOn(base));
        drawCentred(g2, t.getTerrain().getDisplayName(), c.getX(), c.getY() - scale * 0.55);
        if (t.getNumber() != 0) {
            double r = scale * 0.32;
            g2.setColor(Palette.TOKEN);
            g2.fill(new Ellipse2D.Double(c.getX() - r, c.getY() - r, 2 * r, 2 * r));
            g2.setColor(Palette.INK);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new Ellipse2D.Double(c.getX() - r, c.getY() - r, 2 * r, 2 * r));
            boolean red = t.getNumber() == 6 || t.getNumber() == 8;
            g2.setColor(red ? Palette.TOKEN_RED : Palette.INK);
            g2.setFont(Palette.TOKEN_FONT.deriveFont((float) Math.max(11, scale * 0.3)));
            drawCentred(g2, Integer.toString(t.getNumber()), c.getX(), c.getY() - scale * 0.04);
            double dot = Math.max(2, scale * 0.045);
            double width = t.getPips() * dot * 1.6;
            for (int i = 0; i < t.getPips(); i++) {
                double x = c.getX() - width / 2 + i * dot * 1.6 + dot * 0.3;
                g2.fill(new Ellipse2D.Double(x, c.getY() + r * 0.45, dot, dot));
            }
        }
    }

    private void paintHarbor(Graphics2D g2, Board b, Harbor h) {
        Edge e = b.getEdge(h.edgeId());
        Vertex va = b.getVertex(e.getVertexA());
        Vertex vb = b.getVertex(e.getVertexB());
        double mx = (va.getX() + vb.getX()) / 2;
        double my = (va.getY() + vb.getY()) / 2;
        double len = Math.hypot(mx, my);
        double px = originX + (mx + mx / len * 0.62) * scale;
        double py = originY + (my + my / len * 0.62) * scale;
        g2.setColor(new Color(0x7A5230));
        g2.setStroke(new BasicStroke((float) Math.max(2, scale * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(sx(va), sy(va), px, py));
        g2.draw(new Line2D.Double(sx(vb), sy(vb), px, py));
        double r = scale * 0.3;
        Color fill = h.isGeneric() ? Palette.TOKEN : Palette.of(h.resource());
        g2.setColor(fill);
        g2.fill(new Ellipse2D.Double(px - r, py - r, 2 * r, 2 * r));
        g2.setColor(Palette.INK);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Ellipse2D.Double(px - r, py - r, 2 * r, 2 * r));
        g2.setColor(Palette.textOn(fill));
        g2.setFont(Palette.SMALL.deriveFont(java.awt.Font.BOLD, (float) Math.max(8, scale * 0.15)));
        if (h.isGeneric()) {
            drawCentred(g2, "3:1", px, py);
        } else {
            drawCentred(g2, "2:1", px, py - r * 0.3);
            g2.setFont(Palette.SMALL.deriveFont((float) Math.max(7, scale * 0.11)));
            drawCentred(g2, h.resource().getDisplayName(), px, py + r * 0.38);
        }
    }

    private void paintRoad(Graphics2D g2, Board b, Road r) {
        Edge e = b.getEdge(r.getLocation());
        Vertex va = b.getVertex(e.getVertexA());
        Vertex vb = b.getVertex(e.getVertexB());
        double ax = sx(va) + (sx(vb) - sx(va)) * 0.16;
        double ay = sy(va) + (sy(vb) - sy(va)) * 0.16;
        double bx = sx(vb) + (sx(va) - sx(vb)) * 0.16;
        double by = sy(vb) + (sy(va) - sy(vb)) * 0.16;
        g2.setColor(Palette.INK);
        g2.setStroke(new BasicStroke((float) (scale * 0.17), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(ax, ay, bx, by));
        g2.setColor(Palette.player(r.getOwner().getSeat()));
        g2.setStroke(new BasicStroke((float) (scale * 0.11), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(ax, ay, bx, by));
    }

    private void paintBuilding(Graphics2D g2, Vertex v, Building building) {
        double x = sx(v);
        double y = sy(v);
        double s = scale * (building.getType() == BuildingType.CITY ? 0.3 : 0.22);
        Path2D shape = new Path2D.Double();
        if (building.getType() == BuildingType.CITY) {
            // a tower on the left and a hall on the right
            shape.moveTo(x - s, y + s * 0.8);
            shape.lineTo(x - s, y - s * 0.5);
            shape.lineTo(x - s * 0.5, y - s * 1.1);
            shape.lineTo(x, y - s * 0.5);
            shape.lineTo(x, y - s * 0.1);
            shape.lineTo(x + s, y - s * 0.1);
            shape.lineTo(x + s, y + s * 0.8);
        } else {
            shape.moveTo(x - s * 0.8, y + s * 0.8);
            shape.lineTo(x - s * 0.8, y - s * 0.2);
            shape.lineTo(x, y - s);
            shape.lineTo(x + s * 0.8, y - s * 0.2);
            shape.lineTo(x + s * 0.8, y + s * 0.8);
        }
        shape.closePath();
        g2.setColor(Palette.player(building.getOwner().getSeat()));
        g2.fill(shape);
        g2.setColor(Palette.INK);
        g2.setStroke(new BasicStroke((float) Math.max(1.5, scale * 0.04)));
        g2.draw(shape);
    }

    private void paintRobber(Graphics2D g2, Point2D centre) {
        double x = centre.getX() - scale * 0.5;
        double y = centre.getY() + scale * 0.05;
        double s = scale * 0.18;
        g2.setColor(new Color(0x2B2B2B));
        g2.fill(new Ellipse2D.Double(x - s * 0.55, y - s * 1.9, s * 1.1, s * 1.1));
        Path2D body = new Path2D.Double();
        body.moveTo(x - s * 0.8, y + s);
        body.quadTo(x - s * 0.7, y - s, x, y - s * 1.1);
        body.quadTo(x + s * 0.7, y - s, x + s * 0.8, y + s);
        body.closePath();
        g2.fill(body);
        g2.setColor(new Color(0xD9D9D9));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(body);
    }

    private void paintTargets(Graphics2D g2, Board b) {
        for (int id : targets) {
            boolean hot = id == hover;
            Color c = hot ? Palette.TARGET_HOVER : Palette.TARGET;
            g2.setColor(c);
            switch (mode) {
                case ROBBER -> {
                    g2.setStroke(new BasicStroke((float) (scale * (hot ? 0.12 : 0.06))));
                    g2.draw(hexPath(b, b.getTile(id), 0.9));
                }
                case ROAD -> {
                    Edge e = b.getEdge(id);
                    g2.setStroke(new BasicStroke((float) (scale * (hot ? 0.16 : 0.1)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Line2D.Double(sx(b.getVertex(e.getVertexA())), sy(b.getVertex(e.getVertexA())),
                            sx(b.getVertex(e.getVertexB())), sy(b.getVertex(e.getVertexB()))));
                }
                case SETTLEMENT, CITY -> {
                    Vertex v = b.getVertex(id);
                    double r = scale * (hot ? 0.2 : 0.14);
                    g2.fill(new Ellipse2D.Double(sx(v) - r, sy(v) - r, 2 * r, 2 * r));
                    g2.setColor(Palette.INK);
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.draw(new Ellipse2D.Double(sx(v) - r, sy(v) - r, 2 * r, 2 * r));
                }
                case NONE -> {
                    // nothing to highlight
                }
            }
        }
    }

    private static void drawCentred(Graphics2D g2, String text, double x, double y) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, (float) (x - fm.stringWidth(text) / 2.0), (float) (y + (fm.getAscent() - fm.getDescent()) / 2.0));
    }
}
