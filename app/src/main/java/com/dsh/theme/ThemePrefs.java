package com.dsh.theme;

import android.content.Context;
import android.content.SharedPreferences;

/** Persists the user's theme mode and remaster appearance preferences. */
public final class ThemePrefs {

    private static final String PREFS = "agy_prefs";
    private static final String KEY_MODE = "theme_mode_v3";
    private static final String KEY_ACCENT = "remaster_accent_v1";
    private static final String KEY_FONT_SCALE = "remaster_font_scale_v1";
    private static final String KEY_SMOOTH_ANIM = "remaster_smooth_anim_v1";
    private static final String KEY_TOUCH_BUTTONS = "remaster_touch_buttons_v1";

    private ThemePrefs() {
    }

    private static SharedPreferences prefs(Context appContext) {
        return appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int load(Context appContext) {
        return prefs(appContext).getInt(KEY_MODE, ThemeColors.MODE_SYSTEM);
    }

    public static void save(Context appContext, int mode) {
        prefs(appContext).edit().putInt(KEY_MODE, mode).apply();
    }

    public static String loadAccent(Context appContext) {
        return ThemeColors.normalizeAccent(
                prefs(appContext).getString(KEY_ACCENT, ThemeColors.ACCENT_BLUE));
    }

    public static void saveAccent(Context appContext, String accent) {
        prefs(appContext).edit().putString(KEY_ACCENT, ThemeColors.normalizeAccent(accent)).apply();
    }

    public static String loadFontScale(Context appContext) {
        return ThemeColors.normalizeFontScale(
                prefs(appContext).getString(KEY_FONT_SCALE, ThemeColors.FONT_MEDIUM));
    }

    public static void saveFontScale(Context appContext, String scale) {
        prefs(appContext).edit()
                .putString(KEY_FONT_SCALE, ThemeColors.normalizeFontScale(scale)).apply();
    }

    public static boolean loadSmoothAnimations(Context appContext) {
        return prefs(appContext).getBoolean(KEY_SMOOTH_ANIM, true);
    }

    public static void saveSmoothAnimations(Context appContext, boolean enabled) {
        prefs(appContext).edit().putBoolean(KEY_SMOOTH_ANIM, enabled).apply();
    }

    public static boolean loadComfortableButtons(Context appContext) {
        return prefs(appContext).getBoolean(KEY_TOUCH_BUTTONS, true);
    }

    public static void saveComfortableButtons(Context appContext, boolean enabled) {
        prefs(appContext).edit().putBoolean(KEY_TOUCH_BUTTONS, enabled).apply();
    }
}
