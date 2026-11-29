package com.logitrack.ui;

import com.logitrack.model.PriorityLevel;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Centralized design tokens and typography for LogiTrack supporting live switching
 * between the warm Light theme and the deep slate Dark theme.
 */
public final class Theme {

    private static boolean darkMode = false;

    private Theme() {
    }

    // Core canvas and surfaces (updated dynamically by setDarkMode)
    public static Color CANVAS_BG = new Color(0xF8, 0xF6, 0xF5);
    public static Color SURFACE_WHITE = new Color(0xFF, 0xFF, 0xFF);
    public static Color SURFACE_WARM_TINT = new Color(0xF3, 0xEF, 0xEA);
    public static Color SURFACE_SOFT_ROW = new Color(0xFA, 0xF8, 0xF6);

    // Borders and dividers
    public static Color BORDER_HAIRLINE = new Color(0xE7, 0xE2, 0xDD);
    public static Color BORDER_CARD_ACTIVE = new Color(0xDF, 0xC9, 0xBA);
    public static Color BORDER_STRONG = new Color(0xD6, 0xCE, 0xC7);

    // Text hierarchy
    public static Color TEXT_PRIMARY = new Color(0x18, 0x18, 0x1B);
    public static Color TEXT_SECONDARY = new Color(0x6B, 0x72, 0x80);
    public static Color TEXT_MUTED = new Color(0x9C, 0xA3, 0xAF);

    // Brand orange accent gradient (#FF3301 -> #FF6100)
    public static final Color ORANGE_START = new Color(0xFF, 0x33, 0x01);
    public static final Color ORANGE_END = new Color(0xFF, 0x61, 0x00);
    public static final Color ORANGE_PRIMARY = new Color(0xFF, 0x4D, 0x00);
    public static Color ORANGE_SOFT_BG = new Color(0xFF, 0xEA, 0xD5);
    public static Color ORANGE_SOFT_TEXT = new Color(0xB4, 0x3A, 0x0E);
    public static Color PROGRESS_TRACK = new Color(0xEF, 0xEB, 0xE7);

    // Warm amber search highlight
    public static Color AMBER_ROW_BG = new Color(0xFF, 0xF4, 0xE5);
    public static Color AMBER_ROW_BORDER = new Color(0xF9, 0x73, 0x16);

    // Priority pill colors
    public static final Color PRIORITY_CRITICAL = new Color(0xE1, 0x2D, 0x2D);
    public static final Color PRIORITY_EXPRESS = new Color(0x25, 0x63, 0xEB);
    public static final Color PRIORITY_STANDARD = new Color(0x7A, 0x7F, 0x87);

    // Bay loaded parcel chips
    public static Color CHIP_BLUE_BG = new Color(0xDB, 0xEA, 0xFE);
    public static Color CHIP_BLUE_FG = new Color(0x1E, 0x3A, 0x8A);
    public static Color CHIP_GRAY_BG = new Color(0xEB, 0xE8, 0xE4);
    public static Color CHIP_GRAY_FG = new Color(0x3F, 0x3F, 0x46);

    // BST tree palette
    public static final Color BST_NODE_RING = new Color(0xE0, 0x53, 0x24);
    public static final Color BST_STATUS_WAITING = new Color(0xE0, 0x53, 0x24);
    public static final Color BST_STATUS_LOADED = new Color(0x3B, 0x82, 0xF6);
    public static final Color BST_STATUS_DISPATCHED = new Color(0x10, 0xB9, 0x81);
    public static Color BST_LINK = new Color(0xD8, 0xCE, 0xC4);
    public static final Color BST_ACTIVE_FILL = new Color(0x7C, 0x82, 0x29);
    public static final Color BST_ACTIVE_RING = new Color(0x9E, 0x9D, 0x24);
    public static Color BST_ACTIVE_HALO = new Color(0xEC, 0xED, 0xCC);

    // Workflow banners & toggle switch
    public static Color BANNER_BG = new Color(0xFF, 0xF7, 0xED);
    public static Color BANNER_BORDER = new Color(0xFD, 0xBA, 0x74);
    public static Color TOGGLE_OFF_TRACK = new Color(0xD6, 0xCE, 0xC7);
    public static final Color TOGGLE_ON_TRACK = ORANGE_PRIMARY;

    // Verification PASS / FAIL pills
    public static Color PASS_BG = new Color(0xDC, 0xFC, 0xE7);
    public static Color PASS_BORDER = new Color(0x86, 0xEF, 0xAC);
    public static Color PASS_FG = new Color(0x15, 0x80, 0x3D);
    public static Color FAIL_BG = new Color(0xFE, 0xE2, 0xE2);
    public static Color FAIL_BORDER = new Color(0xFC, 0xA5, 0xA5);
    public static Color FAIL_FG = new Color(0xB9, 0x1C, 0x1C);

    // Typography
    private static final String FONT_FAMILY = "Segoe UI";
    public static final Font FONT_BRAND = new Font(FONT_FAMILY, Font.BOLD, 18);
    public static final Font FONT_PAGE_TITLE = new Font(FONT_FAMILY, Font.BOLD, 21);
    public static final Font FONT_SECTION_TITLE = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font FONT_CARD_TITLE = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_METRIC_VALUE = new Font(FONT_FAMILY, Font.BOLD, 17);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_BADGE = new Font(FONT_FAMILY, Font.BOLD, 10);

    public static boolean isDarkMode() {
        return darkMode;
    }

    /**
     * Switches all color tokens between warm Light Mode and deep slate Dark Mode.
     */
    public static void setDarkMode(boolean enabled) {
        darkMode = enabled;
        if (enabled) {
            CANVAS_BG = new Color(0x0F, 0x17, 0x2A);
            SURFACE_WHITE = new Color(0x1E, 0x29, 0x3B);
            SURFACE_WARM_TINT = new Color(0x28, 0x35, 0x48);
            SURFACE_SOFT_ROW = new Color(0x17, 0x21, 0x33);

            BORDER_HAIRLINE = new Color(0x33, 0x41, 0x55);
            BORDER_CARD_ACTIVE = new Color(0xEA, 0x58, 0x0C);
            BORDER_STRONG = new Color(0x47, 0x55, 0x69);

            TEXT_PRIMARY = new Color(0xF8, 0xFA, 0xFC);
            TEXT_SECONDARY = new Color(0x94, 0xA3, 0xB8);
            TEXT_MUTED = new Color(0x64, 0x74, 0x8B);

            ORANGE_SOFT_BG = new Color(0x43, 0x1A, 0x0C);
            ORANGE_SOFT_TEXT = new Color(0xFD, 0xBA, 0x74);
            PROGRESS_TRACK = new Color(0x33, 0x41, 0x55);

            AMBER_ROW_BG = new Color(0x3B, 0x24, 0x0C);
            AMBER_ROW_BORDER = new Color(0xFB, 0x92, 0x3C);

            CHIP_BLUE_BG = new Color(0x1E, 0x3A, 0x5F);
            CHIP_BLUE_FG = new Color(0x93, 0xC5, 0xFD);
            CHIP_GRAY_BG = new Color(0x33, 0x41, 0x55);
            CHIP_GRAY_FG = new Color(0xE2, 0xE8, 0xF0);

            BST_LINK = new Color(0x47, 0x55, 0x69);
            BST_ACTIVE_HALO = new Color(0x3F, 0x46, 0x19);

            BANNER_BG = new Color(0x26, 0x1B, 0x14);
            BANNER_BORDER = new Color(0x9A, 0x34, 0x12);
            TOGGLE_OFF_TRACK = new Color(0x47, 0x55, 0x69);

            PASS_BG = new Color(0x14, 0x33, 0x23);
            PASS_BORDER = new Color(0x16, 0x65, 0x34);
            PASS_FG = new Color(0x4A, 0xDE, 0x80);
            FAIL_BG = new Color(0x3B, 0x15, 0x18);
            FAIL_BORDER = new Color(0x99, 0x1B, 0x1B);
            FAIL_FG = new Color(0xF8, 0x71, 0x71);
        } else {
            CANVAS_BG = new Color(0xF8, 0xF6, 0xF5);
            SURFACE_WHITE = new Color(0xFF, 0xFF, 0xFF);
            SURFACE_WARM_TINT = new Color(0xF3, 0xEF, 0xEA);
            SURFACE_SOFT_ROW = new Color(0xFA, 0xF8, 0xF6);

            BORDER_HAIRLINE = new Color(0xE7, 0xE2, 0xDD);
            BORDER_CARD_ACTIVE = new Color(0xDF, 0xC9, 0xBA);
            BORDER_STRONG = new Color(0xD6, 0xCE, 0xC7);

            TEXT_PRIMARY = new Color(0x18, 0x18, 0x1B);
            TEXT_SECONDARY = new Color(0x6B, 0x72, 0x80);
            TEXT_MUTED = new Color(0x9C, 0xA3, 0xAF);

            ORANGE_SOFT_BG = new Color(0xFF, 0xEA, 0xD5);
            ORANGE_SOFT_TEXT = new Color(0xB4, 0x3A, 0x0E);
            PROGRESS_TRACK = new Color(0xEF, 0xEB, 0xE7);

            AMBER_ROW_BG = new Color(0xFF, 0xF4, 0xE5);
            AMBER_ROW_BORDER = new Color(0xF9, 0x73, 0x16);

            CHIP_BLUE_BG = new Color(0xDB, 0xEA, 0xFE);
            CHIP_BLUE_FG = new Color(0x1E, 0x3A, 0x8A);
            CHIP_GRAY_BG = new Color(0xEB, 0xE8, 0xE4);
            CHIP_GRAY_FG = new Color(0x3F, 0x3F, 0x46);

            BST_LINK = new Color(0xD8, 0xCE, 0xC4);
            BST_ACTIVE_HALO = new Color(0xEC, 0xED, 0xCC);

            BANNER_BG = new Color(0xFF, 0xF7, 0xED);
            BANNER_BORDER = new Color(0xFD, 0xBA, 0x74);
            TOGGLE_OFF_TRACK = new Color(0xD6, 0xCE, 0xC7);

            PASS_BG = new Color(0xDC, 0xFC, 0xE7);
            PASS_BORDER = new Color(0x86, 0xEF, 0xAC);
            PASS_FG = new Color(0x15, 0x80, 0x3D);
            FAIL_BG = new Color(0xFE, 0xE2, 0xE2);
            FAIL_BORDER = new Color(0xFC, 0xA5, 0xA5);
            FAIL_FG = new Color(0xB9, 0x1C, 0x1C);
        }
    }

    public static Color getPriorityColor(PriorityLevel priority) {
        if (priority == null) {
            return PRIORITY_STANDARD;
        }
        switch (priority) {
            case CRITICAL:
                return PRIORITY_CRITICAL;
            case EXPRESS:
                return PRIORITY_EXPRESS;
            case STANDARD:
            default:
                return PRIORITY_STANDARD;
        }
    }

    public static void enableHighQuality(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    /**
     * Parses tracking numbers entered as "1029", "#1029", or "PKG-1029".
     *
     * @return positive tracking ID, or -1 if invalid
     */
    public static int parseTrackingId(String rawText) {
        if (rawText == null) {
            return -1;
        }
        String trimmed = rawText.trim().toUpperCase();
        if (trimmed.startsWith("PKG-")) {
            trimmed = trimmed.substring(4).trim();
        } else if (trimmed.startsWith("#")) {
            trimmed = trimmed.substring(1).trim();
        }
        if (trimmed.isEmpty()) {
            return -1;
        }
        try {
            int parsed = Integer.parseInt(trimmed);
            return parsed > 0 ? parsed : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    /**
     * Formats parcel tracking identifiers for DSA View ("PKG-3000") vs everyday view ("#3000").
     */
    public static String formatParcelId(int trackingId, boolean dsaMode) {
        return dsaMode ? ("PKG-" + trackingId) : ("#" + trackingId);
    }
}
