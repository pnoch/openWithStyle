package com.aboutmycode.betteropenwith;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;

public class ChoicesTest {
    @Test
    public void missingOrHiddenAutomaticTargetNeverLaunchesAnotherApp() {
        assertFalse(Choices.auto("player", Arrays.asList("browser")));
        assertFalse(Choices.auto("player", Arrays.<String>asList()));
        assertFalse(Choices.auto("", Arrays.asList("")));
        assertTrue(Choices.auto("player", Arrays.asList("browser", "player")));
    }
}
