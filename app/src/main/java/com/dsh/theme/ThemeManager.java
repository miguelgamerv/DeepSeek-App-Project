package com.dsh.theme;

import android.app.Activity;
import android.content.Context;
import android.webkit.WebView;

/**
 * Four user surface modes (system/light/dark/amoled) plus remaster appearance
 * settings (accent color, font scale, motion, comfortable touch buttons).
 */
public final class ThemeManager {

    private final ThemeController controller;

    public ThemeManager(Context context) {
        this.controller = new ThemeController(context);
    }

    public void updateContext(Context context) {
        controller.updateContext(context);
    }

    public int mode() {
        return controller.mode();
    }

    public String modeName() {
        return controller.modeName();
    }

    public boolean isAmoled() {
        return controller.isAmoled();
    }

    /**
     * Persist and apply an explicit "system"/"light"/"dark"/"amoled" choice (from the Web UI).
     * Returns false for any other value. Also keeps the launcher in sync.
     */
    public boolean setTheme(String theme) {
        return controller.setTheme(theme);
    }

    public boolean setThemeByUser(String theme) {
        return controller.setThemeByUser(theme);
    }

    public void onVisualThemeChanged(String visual) {
        controller.onVisualThemeChanged(visual);
    }

    public String getAccent() {
        return controller.getAccent();
    }

    public int getAccentColor() {
        return controller.getAccentColor();
    }

    public String getAccentHex() {
        return controller.getAccentHex();
    }

    public String getFontScale() {
        return controller.getFontScale();
    }

    public boolean isSmoothAnimations() {
        return controller.isSmoothAnimations();
    }

    public boolean isComfortableButtons() {
        return controller.isComfortableButtons();
    }

    public String getRemasterPrefsJson() {
        return controller.getRemasterPrefsJson();
    }

    public boolean applyRemasterPrefsJson(String json) {
        return controller.applyRemasterPrefsJson(json);
    }

    /** Effective theme as a "light"/"dark" string (system/amoled modes resolved). */
    public String getTheme() {
        return controller.getTheme();
    }

    public boolean isDark() {
        return controller.isDark();
    }

    public int getBackgroundColor() {
        return controller.getBackgroundColor();
    }

    public String getBackgroundHex() {
        return controller.getBackgroundHex();
    }

    public String getForegroundHex() {
        return controller.getForegroundHex();
    }

    public void applyLauncherIcon() {
        controller.applyLauncherIcon();
    }

    public void applyToActivity(Activity activity) {
        if (activity != null) {
            ActivityPainter.apply(activity, controller.isDark(), controller.getBackgroundColor());
        }
    }

    public void applyToWebView(WebView webView) {
        WebViewPainter.apply(webView, controller.getBackgroundColor());
    }
}
