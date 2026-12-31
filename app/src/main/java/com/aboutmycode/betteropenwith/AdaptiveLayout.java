package com.aboutmycode.betteropenwith;

/** Pure sizing rules shared by the selector, live preview and settings. */
final class AdaptiveLayout {
    static final int WIDE_DP = 600;
    static final int WIDE_MAX_COLUMNS = 9;
    static final int WIDE_TILE_MAX_DP = 104;
    static final int PHONE_PANEL_MAX_DP = 560;
    static final int SETTINGS_MAX_DP = 920;

    private AdaptiveLayout() {}

    static int panelWidthDp(int windowWidthDp) {
        return panelWidthDp(windowWidthDp, 0);
    }

    static int panelWidthDp(int windowWidthDp, int choice) {
        if (windowWidthDp <= 0) return 320;
        if (choice >= 1 && choice <= 3) {
            int requested = Math.round(windowWidthDp * (70 + choice * 10) / 100f);
            return Math.min(windowWidthDp, Math.max(360, requested));
        }
        if (windowWidthDp >= WIDE_DP) return Math.max(1, Math.round(windowWidthDp * 0.94f));
        return Math.max(1, Math.min(windowWidthDp - 20, PHONE_PANEL_MAX_DP));
    }

    static int settingsWidthDp(int windowWidthDp) {
        if (windowWidthDp <= 0) return 320;
        if (windowWidthDp >= WIDE_DP)
            return Math.max(1, Math.min(Math.round(windowWidthDp * 0.90f), SETTINGS_MAX_DP));
        return Math.min(windowWidthDp, 600);
    }

    static int settingsSidebarDp(int width) {
        return width < WIDE_DP ? 0 : Math.max(192, Math.min(272, width / 4));
    }

    static int gridColumns(int count, int fitting, boolean automatic, int windowWidthDp) {
        if (count <= 0) return 1;
        int columns = Math.max(1, Math.min(fitting, count));
        if (!automatic || windowWidthDp < WIDE_DP) return columns;
        columns = Math.min(columns, WIDE_MAX_COLUMNS);
        int rows = (count + columns - 1) / columns;
        return Math.max(1, (count + rows - 1) / rows);
    }

    static int gridSideInset(int availablePx, int columns, int gapPx, int maxCellPx) {
        if (availablePx <= 0 || columns <= 0 || maxCellPx <= 0) return 0;
        long desired = (long) columns * maxCellPx + (long) Math.max(0, columns - 1) * gapPx;
        if (desired >= availablePx) return 0;
        return (int) ((availablePx - desired) / 2);
    }
}
