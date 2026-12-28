package com.dsh.theme;

/** Resolved colors, surface modes, accent presets, and typography scales. */
public final class ThemeColors {

    public static final int MODE_SYSTEM = 0;
    public static final int MODE_DARK = 1;
    public static final int MODE_LIGHT = 2;
    public static final int MODE_AMOLED = 3;

    public static final int COLOR_DARK = 0xFF0F1115;
    public static final int COLOR_AMOLED = 0xFF000000;
    public static final int COLOR_LIGHT = 0xFFFFFFFF;

    public static final String THEME_SYSTEM = "system";
    public static final String THEME_DARK = "dark";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_AMOLED = "amoled";

    public static final String BG_DARK_HEX = "#0F1115";
    public static final String BG_AMOLED_HEX = "#000000";
    public static final String BG_LIGHT_HEX = "#FFFFFF";
    public static final String FG_DARK_HEX = "#F3F4F6";
    public static final String FG_LIGHT_HEX = "#0F1115";

    public static final String ACCENT_BLUE = "blue";
    public static final String ACCENT_VIOLET = "violet";
    public static final String ACCENT_EMERALD = "emerald";
    public static final String ACCENT_AMBER = "amber";
    public static final String ACCENT_ROSE = "rose";
    public static final String ACCENT_CYAN = "cyan";

    public static final String FONT_SMALL = "s";
    public static final String FONT_MEDIUM = "m";
    public static final String FONT_LARGE = "l";

    private ThemeColors() {
    }

    public static String modeToString(int mode) {
        switch (mode) {
            case MODE_DARK:
                return THEME_DARK;
            case MODE_LIGHT:
                return THEME_LIGHT;
            case MODE_AMOLED:
                return THEME_AMOLED;
            default:
                return THEME_SYSTEM;
        }
    }

    public static String normalizeAccent(String accent) {
        if (accent == null) {
            return ACCENT_BLUE;
        }
        String lower = accent.trim().toLowerCase();
        if (ACCENT_VIOLET.equals(lower) || ACCENT_EMERALD.equals(lower)
                || ACCENT_AMBER.equals(lower) || ACCENT_ROSE.equals(lower)
                || ACCENT_CYAN.equals(lower) || ACCENT_BLUE.equals(lower)) {
            return lower;
        }
        return ACCENT_BLUE;
    }

    public static int accentColorInt(String accent) {
        String norm = normalizeAccent(accent);
        if (ACCENT_VIOLET.equals(norm)) return 0xFF8B5CF6;
        if (ACCENT_EMERALD.equals(norm)) return 0xFF10B981;
        if (ACCENT_AMBER.equals(norm)) return 0xFFF59E0B;
        if (ACCENT_ROSE.equals(norm)) return 0xFFF43F5E;
        if (ACCENT_CYAN.equals(norm)) return 0xFF06B6D4;
        return 0xFF4D6BFE;
    }

    public static String accentHex(String accent) {
        String norm = normalizeAccent(accent);
        if (ACCENT_VIOLET.equals(norm)) return "#8B5CF6";
        if (ACCENT_EMERALD.equals(norm)) return "#10B981";
        if (ACCENT_AMBER.equals(norm)) return "#F59E0B";
        if (ACCENT_ROSE.equals(norm)) return "#F43F5E";
        if (ACCENT_CYAN.equals(norm)) return "#06B6D4";
        return "#4D6BFE";
    }

    public static String normalizeFontScale(String scale) {
        if (scale == null) {
            return FONT_MEDIUM;
        }
        String lower = scale.trim().toLowerCase();
        if (FONT_SMALL.equals(lower) || FONT_LARGE.equals(lower) || FONT_MEDIUM.equals(lower)) {
            return lower;
        }
        return FONT_MEDIUM;
    }
}
