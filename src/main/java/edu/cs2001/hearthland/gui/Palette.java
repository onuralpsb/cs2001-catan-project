package edu.cs2001.hearthland.gui;

import edu.cs2001.hearthland.model.BuildingType;
import edu.cs2001.hearthland.model.ResourceType;

import java.awt.Color;
import java.awt.Font;

/** Colours and fonts of the original Hearthland card design. */
final class Palette {

    static final Color TABLE = new Color(0x2F4A3A);
    static final Color TABLE_LIGHT = new Color(0x3C5C48);
    static final Color PAPER = new Color(0xFBF6E9);
    static final Color INK = new Color(0x2B2B2B);
    static final Color MUTED_INK = new Color(0x5E5A52);
    static final Color SELECTED = new Color(0x1E6FD9);
    static final Color AFFORDABLE = new Color(0x2EAD5B);
    static final Color ACTIVE_PLAYER = new Color(0xF2C14E);
    static final Color EVENT = new Color(0x4A4E69);
    static final Color CARD_BACK = new Color(0x6B4F3A);

    static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 13);
    static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 9);
    static final Font BIG = new Font(Font.SANS_SERIF, Font.BOLD, 18);

    private Palette() {
    }

    static Color of(ResourceType t) {
        return switch (t) {
            case BRICK -> new Color(0xB5502B);
            case WOOD -> new Color(0x2E6B30);
            case WOOL -> new Color(0x8FC255);
            case GRAIN -> new Color(0xE3B23C);
            case ORE -> new Color(0x6F7680);
        };
    }

    static Color of(BuildingType t) {
        return switch (t) {
            case ROAD -> new Color(0x3E7CB1);
            case SETTLEMENT -> new Color(0xD9A62E);
            case CITY -> new Color(0xE07B2B);
            case METROPOLIS -> new Color(0xC2414F);
            case KNIGHT -> new Color(0x8462B3);
        };
    }

    /** Two-letter abbreviation printed in resource chips. */
    static String abbreviation(ResourceType t) {
        return switch (t) {
            case BRICK -> "Br";
            case WOOD -> "Wd";
            case WOOL -> "Wl";
            case GRAIN -> "Gr";
            case ORE -> "Or";
        };
    }

    /** Readable text colour on top of a background colour. */
    static Color textOn(Color background) {
        double lum = (0.299 * background.getRed() + 0.587 * background.getGreen() + 0.114 * background.getBlue()) / 255;
        return lum > 0.6 ? INK : Color.WHITE;
    }
}
