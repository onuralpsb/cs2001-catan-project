package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.Settlement;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Regression test: a card painted partly outside the clip of its container (e.g. a scrolled
 * viewport) must not paint over neighbouring components. Runs headless.
 */
class CardPainterTest {

    @Test
    void cardPaintingRespectsTheClipOfTheEnclosingComponent() {
        BufferedImage img = new BufferedImage(200, 220, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, 200, 220);
        g.setClip(0, 0, 60, 220); // only the left 60 px are "visible"
        CardPainter.paint(g, new Settlement("B-SETTLEMENT-01", false), 0, 0, 128, 204, false);
        g.dispose();
        assertNotEquals(Color.BLACK.getRGB(), img.getRGB(30, 100), "inside the clip the card is painted");
        for (int y = 0; y < 204; y += 4) {
            for (int x = 60; x < 128; x += 4) {
                assertEquals(Color.BLACK.getRGB(), img.getRGB(x, y), "painted outside the clip at " + x + "," + y);
            }
        }
    }
}
