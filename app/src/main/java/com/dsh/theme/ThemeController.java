package com.dsh.theme;

import android.app.Activity;
import android.content.Context;

import com.dsh.util.MainThreadPost;

import org.json.JSONObject;

/** Owns the persisted theme mode, remaster appearance preferences, and resolved context. */
public final class ThemeController {

    private final Context appContext;
    private Context currentContext;
    private int mode;
    private String accent;
    private String fontScale;
    private boolean smoothAnimations;
    private boolean comfortableButtons;

    public ThemeController(Context context) {
        this.appContext = context.getApplicationContext();
        this.currentContext = context;
        this.mode = ThemePrefs.load(this.appContext);
        this.accent = ThemePrefs.loadAccent(this.appContext);
        this.fontScale = ThemePrefs.loadFontScale(this.appContext);
        this.smoothAnimations = ThemePrefs.loadSmoothAnimations(this.appContext);
        this.comfortableButtons = ThemePrefs.loadComfortableButtons(this.appContext);
    }

    public void updateContext(Context context) {
        if (context != null) {
            this.currentContext = context;
        }
    }

    public int mode() {
        return mode;
    }

    public String modeName() {
        return ThemeColors.modeToString(mode);
    }

    public boolean isAmoled() {
        return mode == ThemeColors.MODE_AMOLED;
    }

    public String getAccent() {
        return accent;
    }

    public int getAccentColor() {
        return ThemeColors.accentColorInt(accent);
    }

    public String getAccentHex() {
        return ThemeColors.accentHex(accent);
    }

    public String getFontScale() {
        return fontScale;
    }

    public boolean isSmoothAnimations() {
        return smoothAnimations;
    }

    public boolean isComfortableButtons() {
        return comfortableButtons;
    }

    public void setMode(int newMode) {
        if (newMode < ThemeColors.MODE_SYSTEM || newMode > ThemeColors.MODE_AMOLED) {
            return;
        }
        this.mode = newMode;
        ThemePrefs.save(appContext, newMode);
    }

    public void setAccent(String newAccent) {
        String normalized = ThemeColors.normalizeAccent(newAccent);
        this.accent = normalized;
        ThemePrefs.saveAccent(appContext, normalized);
    }

    public void setFontScale(String newScale) {
        String normalized = ThemeColors.normalizeFontScale(newScale);
        this.fontScale = normalized;
        ThemePrefs.saveFontScale(appContext, normalized);
    }

    public void setSmoothAnimations(boolean enabled) {
        this.smoothAnimations = enabled;
        ThemePrefs.saveSmoothAnimations(appContext, enabled);
    }

    public void setComfortableButtons(boolean enabled) {
        this.comfortableButtons = enabled;
        ThemePrefs.saveComfortableButtons(appContext, enabled);
    }

    /**
     * Persist and apply an explicit "system"/"light"/"dark"/"amoled" choice (from the Web UI).
     * Returns false for any other value.
     */
    public boolean setTheme(String theme) {
        if (ThemeColors.THEME_LIGHT.equalsIgnoreCase(theme)) {
            setMode(ThemeColors.MODE_LIGHT);
        } else if (ThemeColors.THEME_DARK.equalsIgnoreCase(theme)) {
            setMode(ThemeColors.MODE_DARK);
        } else if (ThemeColors.THEME_AMOLED.equalsIgnoreCase(theme)) {
            setMode(ThemeColors.MODE_AMOLED);
        } else if (ThemeColors.THEME_SYSTEM.equalsIgnoreCase(theme) || "default".equalsIgnoreCase(theme)) {
            setMode(ThemeColors.MODE_SYSTEM);
        } else {
            return false;
        }
        applyActivityPaint();
        return true;
    }

    private void applyActivityPaint() {
        LauncherIconSwitcher.scheduleSwitch(isDark());
        final Activity activity = currentContext instanceof Activity
                ? (Activity) currentContext : null;
        if (activity != null) {
            final boolean dark = isDark();
            final int bg = getBackgroundColor();
            MainThreadPost.post(new Runnable() {
                @Override
                public void run() {
                    ActivityPainter.apply(activity, dark, bg);
                }
            });
        }
    }

    /**
     * User explicitly selected a theme mode in Settings.
     * Updates theme and schedules the launcher icon update without abruptly closing the app.
     */
    public boolean setThemeByUser(String theme) {
        boolean changed = setTheme(theme);
        LauncherIconSwitcher.scheduleSwitch(isDark());
        return changed;
    }

    /** Called when the Web UI paints a visual theme, without clobbering AMOLED or System modes. */
    public void onVisualThemeChanged(final String visual) {
        final boolean dark = "dark".equalsIgnoreCase(visual);
        if (mode == ThemeColors.MODE_AMOLED && dark) {
            applyActivityPaint();
            return;
        }
        if (mode != ThemeColors.MODE_SYSTEM) {
            setMode(dark ? ThemeColors.MODE_DARK : ThemeColors.MODE_LIGHT);
        }
        applyActivityPaint();
    }

    public String getRemasterPrefsJson() {
        JSONObject obj = new JSONObject();
        try {
            obj.put("surface", modeName());
            obj.put("resolvedTheme", getTheme());
            obj.put("isAmoled", isAmoled());
            obj.put("accent", accent);
            obj.put("accentHex", getAccentHex());
            obj.put("fontScale", fontScale);
            obj.put("smoothAnimations", smoothAnimations);
            obj.put("comfortableButtons", comfortableButtons);
        } catch (Exception ignored) {
        }
        return obj.toString();
    }

    public boolean applyRemasterPrefsJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return false;
        }
        try {
            JSONObject obj = new JSONObject(json);
            if (obj.has("surface")) {
                setTheme(obj.optString("surface", modeName()));
            }
            if (obj.has("accent")) {
                setAccent(obj.optString("accent", accent));
            }
            if (obj.has("fontScale")) {
                setFontScale(obj.optString("fontScale", fontScale));
            }
            if (obj.has("smoothAnimations")) {
                setSmoothAnimations(obj.optBoolean("smoothAnimations", smoothAnimations));
            }
            if (obj.has("comfortableButtons")) {
                setComfortableButtons(obj.optBoolean("comfortableButtons", comfortableButtons));
            }
            applyActivityPaint();
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /** Effective theme as a "light"/"dark" string (system/amoled modes resolved). */
    public String getTheme() {
        return isDark() ? ThemeColors.THEME_DARK : ThemeColors.THEME_LIGHT;
    }

    public boolean isDark() {
        return isDark(currentContext != null ? currentContext : appContext);
    }

    public boolean isDark(Context context) {
        Context ctx = context != null ? context
                : (currentContext != null ? currentContext : appContext);
        return ThemeResolver.isDark(mode, ctx);
    }

    public int getBackgroundColor() {
        if (mode == ThemeColors.MODE_AMOLED) {
            return ThemeColors.COLOR_AMOLED;
        }
        return isDark() ? ThemeColors.COLOR_DARK : ThemeColors.COLOR_LIGHT;
    }

    public String getBackgroundHex() {
        if (mode == ThemeColors.MODE_AMOLED) {
            return ThemeColors.BG_AMOLED_HEX;
        }
        return isDark() ? ThemeColors.BG_DARK_HEX : ThemeColors.BG_LIGHT_HEX;
    }

    public String getForegroundHex() {
        return isDark() ? ThemeColors.FG_DARK_HEX : ThemeColors.FG_LIGHT_HEX;
    }

    public boolean isLauncherDark() {
        return isDark();
    }

    public void applyLauncherIcon() {
        LauncherIconSwitcher.apply(currentContext != null ? currentContext : appContext, isLauncherDark());
    }
}
