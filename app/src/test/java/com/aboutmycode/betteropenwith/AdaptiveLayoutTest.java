package com.aboutmycode.betteropenwith;

import static org.junit.Assert.*;

import org.junit.Test;

public class AdaptiveLayoutTest {
    @Test
    public void wideWindowsUseNearlyAllAvailableWidth() {
        assertEquals(412, AdaptiveLayout.panelWidthDp(432));
        assertEquals(440, AdaptiveLayout.panelWidthDp(460));
        assertEquals(963, AdaptiveLayout.panelWidthDp(1024));
        assertEquals(920, AdaptiveLayout.settingsWidthDp(1024));
        assertEquals(432, AdaptiveLayout.settingsWidthDp(432));
    }

    @Test
    public void customWidthsRespectWindowAndControlMinimum() {
        assertEquals(819, AdaptiveLayout.panelWidthDp(1024, 1));
        assertEquals(922, AdaptiveLayout.panelWidthDp(1024, 2));
        assertEquals(1024, AdaptiveLayout.panelWidthDp(1024, 3));
        assertEquals(360, AdaptiveLayout.panelWidthDp(400, 1));
        assertEquals(320, AdaptiveLayout.panelWidthDp(320, 1));
        assertEquals(963, AdaptiveLayout.panelWidthDp(1024, 0));
    }

    @Test
    public void settingsKeepRoomForDetailsAcrossFoldSizes() {
        assertEquals(0, AdaptiveLayout.settingsSidebarDp(599));
        assertEquals(192, AdaptiveLayout.settingsSidebarDp(600));
        assertEquals(256, AdaptiveLayout.settingsSidebarDp(1024));
        assertEquals(272, AdaptiveLayout.settingsSidebarDp(1600));
    }

    @Test
    public void wideGridBalancesRowsWithoutChangingPhoneOrManualColumns() {
        assertEquals(7, AdaptiveLayout.gridColumns(14, 10, true, 1024));
        assertEquals(5, AdaptiveLayout.gridColumns(10, 10, true, 1024));
        assertEquals(4, AdaptiveLayout.gridColumns(4, 10, true, 1024));
        assertEquals(4, AdaptiveLayout.gridColumns(14, 4, true, 432));
        assertEquals(10, AdaptiveLayout.gridColumns(14, 10, false, 1024));
        assertEquals(6, AdaptiveLayout.gridColumns(14, 6, false, 1024));
    }

    @Test
    public void wideTilesAreCenteredWithACappedWidth() {
        assertEquals(65, AdaptiveLayout.gridSideInset(1878, 8, 12, 208));
        assertEquals(0, AdaptiveLayout.gridSideInset(400, 4, 12, 208));
        assertEquals(0, AdaptiveLayout.gridSideInset(1878, 0, 12, 208));
    }
}
