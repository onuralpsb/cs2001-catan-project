package edu.cs2001.catan.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/** Two painted dice; blank before the roll. */
final class DiceView extends JPanel {

    private static final int[][][] PIPS = {
            {},
            {{1, 1}},
            {{0, 0}, {2, 2}},
            {{0, 0}, {1, 1}, {2, 2}},
            {{0, 0}, {2, 0}, {0, 2}, {2, 2}},
            {{0, 0}, {2, 0}, {1, 1}, {0, 2}, {2, 2}},
            {{0, 0}, {2, 0}, {0, 1}, {2, 1}, {0, 2}, {2, 2}}};

    private int die1;
    private int die2;

    DiceView() {
        setPreferredSize(new Dimension(110, 50));
        setMinimumSize(new Dimension(110, 50));
    }

    void setDice(int die1, int die2) {
        this.die1 = die1;
        this.die2 = die2;
        getAccessibleContext().setAccessibleDescription(die1 == 0 ? "not rolled" : die1 + " and " + die2);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int size = Math.min(getHeight() - 4, (getWidth() - 12) / 2);
        paintDie(g2, 2, 2, size, die1);
        paintDie(g2, size + 10, 2, size, die2);
        g2.dispose();
    }

    private static void paintDie(Graphics2D g2, int x, int y, int size, int value) {
        RoundRectangle2D face = new RoundRectangle2D.Double(x, y, size, size, size / 4.0, size / 4.0);
        g2.setColor(value == 0 ? new Color(255, 255, 255, 90) : Color.WHITE);
        g2.fill(face);
        g2.setColor(Palette.INK);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(face);
        if (value == 0) {
            return;
        }
        double cell = size / 3.0;
        double r = size / 9.0;
        for (int[] p : PIPS[value]) {
            double cx = x + cell * p[0] + cell / 2;
            double cy = y + cell * p[1] + cell / 2;
            g2.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        }
    }
}
