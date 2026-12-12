package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.BuildingCard;
import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.Card;
import edu.cs2001.hearthland.model.EventCard;
import edu.cs2001.hearthland.model.ResourceBundle;
import edu.cs2001.hearthland.model.ResourceCard;
import edu.cs2001.hearthland.model.ResourceType;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Draws card faces with Java2D. Used by the market, the tableaux and dialogs. */
final class CardPainter {

    private CardPainter() {
    }

    static void prepare(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    /** Paints a full card face into the given rectangle. */
    static void paint(Graphics2D g, Card card, int x, int y, int w, int h, boolean compact) {
        prepare(g);
        RoundRectangle2D shape = new RoundRectangle2D.Float(x, y, w - 1, h - 1, 10, 10);
        g.setColor(Palette.PAPER);
        g.fill(shape);

        Color header = headerColor(card);
        int headerH = compact ? 16 : 24;
        // intersect with (never replace) the clip of the enclosing component, e.g. a scroll viewport
        Shape previousClip = g.getClip();
        g.clip(shape);
        g.setColor(header);
        g.fillRect(x, y, w, headerH);
        g.setClip(previousClip);

        g.setColor(Palette.textOn(header));
        g.setFont(compact ? Palette.SMALL.deriveFont(Font.BOLD) : Palette.TITLE);
        drawCentered(g, shortName(card, compact), x, y, w, headerH);

        if (card instanceof BuildingCard b) {
            paintCost(g, b.getCost(), x + 5, y + headerH + 4, compact);
            int iconTop = y + headerH + (compact ? 16 : 26);
            int iconSize = compact ? Math.min(w - 20, 26) : 34;
            paintIcon(g, b.getType(), x + w / 2, iconTop + iconSize / 2, iconSize);
            if (b.getVictoryPoints() > 0) {
                paintBadge(g, b.getVictoryPoints() + " VP", x + 5, y + h - (compact ? 16 : 22), compact);
            }
            if (b.isStartingCard()) {
                g.setFont(Palette.SMALL);
                g.setColor(Palette.MUTED_INK);
                g.drawString("start", x + w - 30, y + h - 6);
            }
            if (!compact) {
                paintText(g, card.getRulesText(), x + 6, iconTop + iconSize + 6, w - 12, y + h - 26);
            }
        } else if (card instanceof ResourceCard r) {
            g.setColor(Palette.of(r.getType()));
            g.fillOval(x + w / 2 - 22, y + h / 2 - 22, 44, 44);
        } else if (card instanceof EventCard) {
            paintText(g, card.getRulesText(), x + 6, y + headerH + 8, w - 12, y + h - 6);
        }

        g.setColor(Palette.INK);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(shape);
    }

    /** Back of a face-down card. */
    static void paintBack(Graphics2D g, int x, int y, int w, int h, String label) {
        prepare(g);
        RoundRectangle2D shape = new RoundRectangle2D.Float(x, y, w - 1, h - 1, 10, 10);
        g.setColor(Palette.CARD_BACK);
        g.fill(shape);
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x + 6, y + 6, w - 13, h - 13, 8, 8);
        g.setColor(Color.WHITE);
        g.setFont(Palette.BODY.deriveFont(Font.BOLD));
        drawCentered(g, label, x, y, w, h);
        g.setColor(Palette.INK);
        g.setStroke(new BasicStroke(1.2f));
        g.draw(shape);
    }

    private static Color headerColor(Card card) {
        if (card instanceof BuildingCard b) {
            return Palette.of(b.getType());
        }
        if (card instanceof ResourceCard r) {
            return Palette.of(r.getType());
        }
        return Palette.EVENT;
    }

    private static String shortName(Card card, boolean compact) {
        String name = card.getName();
        if (compact && name.startsWith("Metropolis: ")) {
            return "Metropolis";
        }
        return name;
    }

    static void paintCost(Graphics2D g, ResourceBundle cost, int x, int y, boolean compact) {
        int d = compact ? 9 : 14;
        int cx = x;
        for (ResourceType t : ResourceType.values()) {
            for (int i = 0; i < cost.get(t); i++) {
                paintChip(g, t, cx, y, d, !compact);
                cx += d + 2;
            }
        }
    }

    static void paintChip(Graphics2D g, ResourceType t, int x, int y, int d, boolean withLetters) {
        g.setColor(Palette.of(t));
        g.fillOval(x, y, d, d);
        g.setColor(Palette.INK);
        g.drawOval(x, y, d, d);
        if (withLetters) {
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(7, d - 6)));
            g.setColor(Palette.textOn(Palette.of(t)));
            drawCentered(g, Palette.abbreviation(t).substring(0, 1), x, y, d, d);
        }
    }

    private static void paintBadge(Graphics2D g, String text, int x, int y, boolean compact) {
        g.setFont(compact ? Palette.SMALL.deriveFont(Font.BOLD) : Palette.BODY.deriveFont(Font.BOLD));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 8;
        int h = fm.getHeight();
        g.setColor(new Color(0x7A2E2E));
        g.fillRoundRect(x, y, w, h, 8, 8);
        g.setColor(Color.WHITE);
        drawCentered(g, text, x, y, w, h);
    }

    /** Simple original pictograms for each building type. */
    static void paintIcon(Graphics2D g, BuildingType type, int cx, int cy, int size) {
        Color c = Palette.of(type).darker();
        g.setColor(c);
        int s = size;
        switch (type) {
            case ROAD -> {
                g.setStroke(new BasicStroke(Math.max(3, s / 6f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(cx - s / 2, cy + s / 3, cx + s / 2, cy - s / 3);
                g.setColor(Palette.PAPER);
                g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{3f, 3f}, 0f));
                g.drawLine(cx - s / 2, cy + s / 3, cx + s / 2, cy - s / 3);
            }
            case SETTLEMENT -> house(g, cx, cy, s);
            case CITY -> {
                house(g, cx - s / 4, cy + s / 10, (int) (s * 0.7));
                house(g, cx + s / 4, cy - s / 10, (int) (s * 0.8));
            }
            case METROPOLIS -> {
                g.fillRect(cx - s / 6, cy - s / 2, s / 3, s);
                g.fillRect(cx - s / 2, cy - s / 6, s / 4, (int) (s * 0.66));
                g.fillRect(cx + s / 4, cy - s / 4, s / 4, (int) (s * 0.75));
            }
            case KNIGHT -> {
                Polygon shield = new Polygon(
                        new int[]{cx - s / 3, cx + s / 3, cx + s / 3, cx, cx - s / 3},
                        new int[]{cy - s / 2, cy - s / 2, cy + s / 8, cy + s / 2, cy + s / 8}, 5);
                g.fillPolygon(shield);
                g.setColor(Palette.PAPER);
                g.setStroke(new BasicStroke(2f));
                g.drawLine(cx, cy - s / 3, cx, cy + s / 4);
                g.drawLine(cx - s / 5, cy - s / 8, cx + s / 5, cy - s / 8);
            }
        }
        g.setStroke(new BasicStroke(1f));
    }

    private static void house(Graphics2D g, int cx, int cy, int s) {
        Polygon roof = new Polygon(new int[]{cx - s / 2, cx, cx + s / 2}, new int[]{cy - s / 8, cy - s / 2, cy - s / 8}, 3);
        g.fillPolygon(roof);
        g.fillRect(cx - s / 3, cy - s / 8, (int) (s * 0.66), (int) (s * 0.6));
    }

    static void drawCentered(Graphics2D g, String text, int x, int y, int w, int h) {
        FontMetrics fm = g.getFontMetrics();
        int tx = x + (w - fm.stringWidth(text)) / 2;
        int ty = y + (h - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, tx, ty);
    }

    /** Word-wrapped text clipped at {@code maxY}. */
    static void paintText(Graphics2D g, String text, int x, int y, int width, int maxY) {
        g.setFont(Palette.SMALL);
        g.setColor(Palette.INK);
        FontMetrics fm = g.getFontMetrics();
        int lineY = y + fm.getAscent();
        for (String line : wrap(text, fm, width)) {
            if (lineY > maxY) {
                break;
            }
            g.drawString(line, x, lineY);
            lineY += fm.getHeight();
        }
    }

    static List<String> wrap(String text, FontMetrics fm, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (fm.stringWidth(candidate) > width && !line.isEmpty()) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }
}
