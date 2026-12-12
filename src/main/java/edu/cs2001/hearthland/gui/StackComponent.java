package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.BuildingCard;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JComponent;

/**
 * Draws a pile of small cards. Vertical stacks show settlement sites (only the top card is
 * fully visible); horizontal stacks show the road row and the knight row.
 */
final class StackComponent extends JComponent {

    static final int CARD_W = 66;
    static final int CARD_H = 92;
    private static final int OFFSET = 15;

    private final List<BuildingCard> cards;
    private final boolean horizontal;

    StackComponent(List<BuildingCard> cards, boolean horizontal) {
        this.cards = List.copyOf(cards);
        this.horizontal = horizontal;
        int extra = Math.max(0, cards.size() - 1) * OFFSET;
        Dimension d = horizontal ? new Dimension(CARD_W + extra, CARD_H) : new Dimension(CARD_W, CARD_H + extra);
        setPreferredSize(d);
        setMinimumSize(d);
        setToolTipText(cards.isEmpty() ? null : "<html>" + cards.stream()
                .map(c -> c.getName() + (c == cards.get(cards.size() - 1) ? " (visible)" : " (covered)"))
                .collect(Collectors.joining("<br>")) + "</html>");
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            for (int i = 0; i < cards.size(); i++) {
                int x = horizontal ? i * OFFSET : 0;
                int y = horizontal ? 0 : i * OFFSET;
                CardPainter.paint(g2, cards.get(i), x, y, CARD_W, CARD_H, true);
            }
        } finally {
            g2.dispose();
        }
    }
}
