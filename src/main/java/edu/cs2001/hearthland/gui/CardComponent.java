package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.Card;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.JComponent;

/** A clickable, custom-painted card in the market. */
final class CardComponent extends JComponent {

    static final Dimension SIZE = new Dimension(128, 204);

    private final Card card;
    private boolean selected;
    private boolean affordable;

    CardComponent(Card card, Consumer<Card> onClick, Consumer<Card> onDoubleClick) {
        this.card = card;
        setPreferredSize(SIZE);
        setMinimumSize(SIZE);
        setToolTipText("<html><b>" + card.getName() + "</b><br>" + card.getRulesText() + "</html>");
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 2) {
                    onDoubleClick.accept(card);
                } else {
                    onClick.accept(card);
                }
            }
        });
    }

    Card getCard() {
        return card;
    }

    void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    boolean isSelected() {
        return selected;
    }

    void setAffordable(boolean affordable) {
        this.affordable = affordable;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            int pad = 4;
            CardPainter.paint(g2, card, pad, pad, getWidth() - 2 * pad, getHeight() - 2 * pad, false);
            if (selected || affordable) {
                g2.setStroke(new BasicStroke(selected ? 4f : 2.5f));
                g2.setColor(selected ? Palette.SELECTED : Palette.AFFORDABLE);
                g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 12, 12);
            }
            if (affordable && !selected) {
                g2.setColor(new Color(0x2EAD5B));
                g2.setFont(Palette.SMALL);
                g2.drawString("affordable", getWidth() - 56, getHeight() - 8);
            }
        } finally {
            g2.dispose();
        }
    }
}
