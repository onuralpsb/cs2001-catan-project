package edu.cs2001.catan.gui;

import edu.cs2001.catan.model.ResourceType;
import edu.cs2001.catan.model.Terrain;

import java.awt.Color;
import java.awt.Font;

/** Colours and fonts of the application's own visual design (everything is drawn in Java 2D). */
final class Palette {

    static final Color SEA = new Color(0x3B6E8F);
    static final Color SEA_DARK = new Color(0x2C5571);
    static final Color SAND = new Color(0xE8D7A8);
    static final Color PANEL = new Color(0x24333D);
    static final Color PANEL_TEXT = new Color(0xF2EEE3);
    static final Color ACCENT = new Color(0xF2B33D);
    static final Color TOKEN = new Color(0xFBF4E2);
    static final Color TOKEN_RED = new Color(0xB3261E);
    static final Color INK = new Color(0x2B2B2B);
    static final Color TARGET = new Color(255, 255, 255, 170);
    static final Color TARGET_HOVER = new Color(0xF2B33D);
    static final Color ERROR = new Color(0xB00020);
    static final Color OK = new Color(0x1B5E20);

    /** Player colours by seat: crimson, royal blue, amber, teal. */
    private static final Color[] PLAYERS = {
            new Color(0xC62828), new Color(0x1E56A0), new Color(0xE08E0B), new Color(0x00897B)};

    static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    static final Font TOKEN_FONT = new Font(Font.SERIF, Font.BOLD, 18);

    private Palette() {
    }

    static Color player(int seat) {
        return PLAYERS[seat % PLAYERS.length];
    }

    static Color of(Terrain t) {
        return switch (t) {
            case FOREST -> new Color(0x2E7D32);
            case CLAY_PIT -> new Color(0xB5562B);
            case MEADOW -> new Color(0x8BC34A);
            case FARMLAND -> new Color(0xE6B930);
            case QUARRY -> new Color(0x78838C);
            case BADLANDS -> new Color(0xCDB98A);
        };
    }

    static Color of(ResourceType t) {
        return switch (t) {
            case BRICK -> new Color(0xB5562B);
            case WOOD -> new Color(0x2E7D32);
            case WOOL -> new Color(0x7CB342);
            case GRAIN -> new Color(0xD9A61E);
            case ORE -> new Color(0x6E7A83);
        };
    }

    /** Black or white, whichever reads better on {@code background}. */
    static Color textOn(Color background) {
        double luminance = 0.299 * background.getRed() + 0.587 * background.getGreen() + 0.114 * background.getBlue();
        return luminance > 150 ? INK : Color.WHITE;
    }
}
