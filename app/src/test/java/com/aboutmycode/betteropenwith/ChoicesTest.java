package com.aboutmycode.betteropenwith;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;

public class ChoicesTest {
    @Test
    public void automaticColumnsLeaveRoomForLabelsAndRespectManualChoices() {
        assertEquals(4, Choices.columns(416, 0, 1));
        assertEquals(5, Choices.columns(416, 4, 1));
        assertEquals(3, Choices.columns(200, 6, 1));
        assertTrue(Choices.columns(416, 0, 1.5f) < 4);
    }

    @Test
    public void missingOrHiddenAutomaticTargetNeverLaunchesAnotherApp() {
        assertFalse(Choices.auto("player", Arrays.asList("browser")));
        assertFalse(Choices.auto("player", Arrays.<String>asList()));
        assertFalse(Choices.auto("", Arrays.asList("")));
        assertTrue(Choices.auto("player", Arrays.asList("browser", "player")));
    }
}
