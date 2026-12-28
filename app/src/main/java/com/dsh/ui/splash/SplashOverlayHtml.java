package com.dsh.ui.splash;

import android.webkit.WebView;

/** Renders remastered status/failure overlays whose Retry button calls window.SplashRetry. */
public final class SplashOverlayHtml {

    private static final String DEFAULT_ACCENT = "#4D6BFE";

    private SplashOverlayHtml() {
    }

    /** Transient status (e.g. auto-restart in progress): message, optional Retry. */
    public static void show(WebView splashView, String title, String message,
                            String foregroundColor, String backgroundColor, boolean retryable) {
        show(splashView, title, message, foregroundColor, backgroundColor, DEFAULT_ACCENT, retryable);
    }

    public static void show(WebView splashView, String title, String message,
                            String foregroundColor, String backgroundColor, String accentColor,
                            boolean retryable) {
        if (splashView == null) {
            return;
        }
        try {
            splashView.setBackgroundColor(SplashLoadingHtml.parseColor(backgroundColor));
        } catch (Throwable ignored) {
        }
        splashView.loadDataWithBaseURL("https://app.antigravity.local/",
                getOverlayHtml(title, message, foregroundColor, backgroundColor, accentColor, retryable),
                "text/html", "utf-8", null);
    }

    public static String getOverlayHtml(String title, String message,
                                        String foregroundColor, String backgroundColor,
                                        boolean retryable) {
        return getOverlayHtml(title, message, foregroundColor, backgroundColor, DEFAULT_ACCENT, retryable);
    }

    public static String getOverlayHtml(String title, String message,
                                        String foregroundColor, String backgroundColor,
                                        String accentColor, boolean retryable) {
        String safeTitle = escape(title == null ? "Engine Restart Required" : title);
        String safe = escape(message == null ? "Unknown startup error." : message);
        String safeAccent = (accentColor != null && accentColor.startsWith("#")) ? accentColor : DEFAULT_ACCENT;
        boolean dark = isDarkBackground(backgroundColor);

        String cardBg = dark ? "#151820" : "#F4F6FA";
        String cardBorder = dark ? "rgba(255,255,255,0.09)" : "rgba(15,17,21,0.10)";
        String pillBg = dark ? "rgba(255,255,255,0.05)" : "rgba(15,17,21,0.04)";
        String pillBorder = dark ? "rgba(255,255,255,0.12)" : "rgba(15,17,21,0.12)";
        String mutedText = dark ? "rgba(243,244,246,0.62)" : "rgba(15,17,21,0.62)";
        String subtitle = retryable
                ? "An interruption occurred during startup. Review the diagnostics below and retry."
                : "Automatic recovery is in progress. Live diagnostics are shown below.";
        String badgeLabel = retryable ? "SYSTEM RECOVERY" : "AUTO RECOVERY";

        String primaryBtn = retryable
                ? "    <button class=\"btn-primary\" onclick=\"agyRetry()\">\n"
                + "      <svg width=\"16\" height=\"16\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M21 12a9 9 0 1 1-2.64-6.36\"/><polyline points=\"21 3 21 9 15 9\"/></svg>\n"
                + "      <span>Retry Startup</span>\n"
                + "    </button>\n"
                : "";

        return "<!DOCTYPE html>\n"
                + "<html>\n"
                + "<head>\n"
                + "<meta charset=\"utf-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, viewport-fit=cover\">\n"
                + "<style>\n"
                + "  :root {\n"
                + "    --bg: " + backgroundColor + ";\n"
                + "    --fg: " + foregroundColor + ";\n"
                + "    --muted: " + mutedText + ";\n"
                + "    --accent: " + safeAccent + ";\n"
                + "    --card-bg: " + cardBg + ";\n"
                + "    --card-border: " + cardBorder + ";\n"
                + "    --pill-bg: " + pillBg + ";\n"
                + "    --pill-border: " + pillBorder + ";\n"
                + "  }\n"
                + "  * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }\n"
                + "  html, body {\n"
                + "    margin: 0; padding: 0; min-height: 100%; width: 100%;\n"
                + "    background: var(--bg); color: var(--fg);\n"
                + "    font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;\n"
                + "  }\n"
                + "  body {\n"
                + "    display: flex; flex-direction: column; align-items: center;\n"
                + "    padding: max(20px, env(safe-area-inset-top)) 18px max(24px, env(safe-area-inset-bottom));\n"
                + "    min-height: 100vh;\n"
                + "    animation: fadeSlideIn 280ms cubic-bezier(0.22, 1, 0.36, 1) both;\n"
                + "  }\n"
                + "  @keyframes fadeSlideIn {\n"
                + "    from { opacity: 0; transform: translateY(8px); }\n"
                + "    to { opacity: 1; transform: translateY(0); }\n"
                + "  }\n"
                + "  .kicker {\n"
                + "    font-size: 11px; font-weight: 600; letter-spacing: 0.12em;\n"
                + "    color: var(--muted); text-transform: uppercase; margin-bottom: 18px;\n"
                + "  }\n"
                + "  .icon-wrap {\n"
                + "    width: 60px; height: 60px; border-radius: 50%;\n"
                + "    display: flex; align-items: center; justify-content: center;\n"
                + "    background: rgba(244, 114, 72, 0.12);\n"
                + "    border: 1.5px solid rgba(244, 114, 72, 0.45);\n"
                + "    box-shadow: 0 0 28px rgba(244, 114, 72, 0.18);\n"
                + "    color: #F47248;\n"
                + "    margin-bottom: 16px;\n"
                + "  }\n"
                + "  .title {\n"
                + "    font-size: 21px; font-weight: 700; letter-spacing: -0.02em;\n"
                + "    margin: 0 0 8px; text-align: center;\n"
                + "  }\n"
                + "  .subtitle {\n"
                + "    font-size: 13px; line-height: 1.5; color: var(--muted);\n"
                + "    max-width: 340px; text-align: center; margin: 0 0 20px;\n"
                + "  }\n"
                + "  .log-card {\n"
                + "    width: 100%; max-width: 520px; flex: 1 1 auto;\n"
                + "    display: flex; flex-direction: column;\n"
                + "    background: var(--card-bg); border: 1px solid var(--card-border);\n"
                + "    border-radius: 16px; overflow: hidden;\n"
                + "    max-height: 46vh; min-height: 140px;\n"
                + "  }\n"
                + "  .log-bar {\n"
                + "    display: flex; align-items: center; justify-content: space-between;\n"
                + "    padding: 10px 14px; border-bottom: 1px solid var(--card-border);\n"
                + "  }\n"
                + "  .dots { display: inline-flex; gap: 6px; }\n"
                + "  .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--pill-border); }\n"
                + "  .log-pill {\n"
                + "    font-size: 10.5px; font-weight: 600; letter-spacing: 0.06em;\n"
                + "    color: var(--muted); padding: 3px 10px; border-radius: 999px;\n"
                + "    border: 1px solid var(--card-border);\n"
                + "  }\n"
                + "  .msg {\n"
                + "    font-family: 'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;\n"
                + "    font-size: 11.5px; line-height: 1.55;\n"
                + "    color: var(--fg); opacity: 0.88;\n"
                + "    padding: 12px 14px; overflow-y: auto;\n"
                + "    white-space: pre-wrap; word-break: break-word; text-align: left;\n"
                + "  }\n"
                + "  .actions {\n"
                + "    width: 100%; max-width: 520px; margin-top: 20px;\n"
                + "    display: flex; flex-direction: column; gap: 10px;\n"
                + "  }\n"
                + "  .btn-primary {\n"
                + "    width: 100%; min-height: 48px; padding: 12px 20px;\n"
                + "    border: none; border-radius: 999px;\n"
                + "    background: var(--accent); color: #FFFFFF;\n"
                + "    font-family: inherit; font-size: 15px; font-weight: 600;\n"
                + "    display: inline-flex; align-items: center; justify-content: center; gap: 8px;\n"
                + "    cursor: pointer;\n"
                + "    box-shadow: 0 8px 22px -6px var(--accent);\n"
                + "    transition: transform 140ms cubic-bezier(0.22,1,0.36,1), opacity 140ms ease;\n"
                + "  }\n"
                + "  .btn-primary:active { transform: scale(0.97); opacity: 0.9; }\n"
                + "  .sec-row {\n"
                + "    display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px;\n"
                + "  }\n"
                + "  .btn-sec {\n"
                + "    min-height: 44px; padding: 10px 8px;\n"
                + "    border-radius: 999px; border: 1px solid var(--pill-border);\n"
                + "    background: var(--pill-bg); color: var(--fg);\n"
                + "    font-family: inherit; font-size: 12.5px; font-weight: 500;\n"
                + "    display: inline-flex; align-items: center; justify-content: center; gap: 6px;\n"
                + "    cursor: pointer;\n"
                + "    transition: transform 140ms cubic-bezier(0.22,1,0.36,1), background-color 140ms ease;\n"
                + "  }\n"
                + "  .btn-sec:active { transform: scale(0.96); }\n"
                + "</style>\n"
                + "</head>\n"
                + "<body>\n"
                + "  <div class=\"kicker\">" + badgeLabel + "</div>\n"
                + "  <div class=\"icon-wrap\" aria-hidden=\"true\">\n"
                + "    <svg width=\"26\" height=\"26\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z\"/><line x1=\"12\" y1=\"9\" x2=\"12\" y2=\"13\"/><line x1=\"12\" y1=\"17\" x2=\"12.01\" y2=\"17\"/></svg>\n"
                + "  </div>\n"
                + "  <h1 class=\"title\">" + safeTitle + "</h1>\n"
                + "  <p class=\"subtitle\">" + subtitle + "</p>\n"
                + "  <div class=\"log-card\">\n"
                + "    <div class=\"log-bar\">\n"
                + "      <span class=\"dots\"><span class=\"dot\"></span><span class=\"dot\"></span><span class=\"dot\"></span></span>\n"
                + "      <span class=\"log-pill\">DIAGNOSTIC LOG</span>\n"
                + "      <span style=\"width:36px;\"></span>\n"
                + "    </div>\n"
                + "    <div class=\"msg\">" + safe + "</div>\n"
                + "  </div>\n"
                + "  <div class=\"actions\">\n"
                + primaryBtn
                + "    <div class=\"sec-row\">\n"
                + "      <button class=\"btn-sec\" id=\"copyBtn\" onclick=\"agyCopyLogs()\">\n"
                + "        <svg width=\"14\" height=\"14\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><rect x=\"9\" y=\"9\" width=\"13\" height=\"13\" rx=\"2\"/><path d=\"M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1\"/></svg>\n"
                + "        <span>Copy Logs</span>\n"
                + "      </button>\n"
                + "      <button class=\"btn-sec\" onclick=\"agySaveLogs()\">\n"
                + "        <svg width=\"14\" height=\"14\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4\"/><polyline points=\"7 10 12 15 17 10\"/><line x1=\"12\" y1=\"15\" x2=\"12\" y2=\"3\"/></svg>\n"
                + "        <span>Save Logs</span>\n"
                + "      </button>\n"
                + "      <button class=\"btn-sec\" onclick=\"agyBackupProjects()\">\n"
                + "        <svg width=\"14\" height=\"14\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M18 10h-1.26A8 8 0 1 0 9 20h9a5 5 0 0 0 0-10z\"/></svg>\n"
                + "        <span>Backup</span>\n"
                + "      </button>\n"
                + "    </div>\n"
                + "  </div>\n"
                + "  <script>\n"
                + "    function agyRetry() {\n"
                + "      if (window.SplashRetry && window.SplashRetry.retry) window.SplashRetry.retry();\n"
                + "    }\n"
                + "    function agyCopyLogs() {\n"
                + "      if (window.SplashRetry && window.SplashRetry.copyLogs) {\n"
                + "        window.SplashRetry.copyLogs();\n"
                + "        var b = document.getElementById('copyBtn');\n"
                + "        if (b) { var s = b.querySelector('span'); if (s) { s.textContent = 'Copied'; setTimeout(function(){ s.textContent = 'Copy Logs'; }, 1600); } }\n"
                + "      }\n"
                + "    }\n"
                + "    function agySaveLogs() {\n"
                + "      if (window.SplashRetry && window.SplashRetry.saveLogs) window.SplashRetry.saveLogs();\n"
                + "    }\n"
                + "    function agyBackupProjects() {\n"
                + "      if (window.SplashRetry && window.SplashRetry.backupProjects) window.SplashRetry.backupProjects();\n"
                + "    }\n"
                + "  </script>\n"
                + "</body>\n"
                + "</html>\n";
    }

    private static boolean isDarkBackground(String backgroundColor) {
        int color = SplashLoadingHtml.parseColor(backgroundColor);
        double luminance = (0.299 * android.graphics.Color.red(color)
                + 0.587 * android.graphics.Color.green(color)
                + 0.114 * android.graphics.Color.blue(color)) / 255.0;
        return luminance <= 0.5;
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
