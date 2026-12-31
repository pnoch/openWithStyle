package com.aboutmycode.betteropenwith;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.*;

public class SuggestionsTest {
    @Test
    public void siteFrequencyBeatsTypeCountsButOnlyForEligibleApps() {
        Map<String, Long> counts = new HashMap<>();
        counts.put("browser", 20L);
        counts.put("player", 2L);
        counts.put("viewer", 3L);
        List<String> eligible = Arrays.asList("browser", "player", "viewer", "unused");
        String history = "other:browser,site:viewer,site:player,site:player,site:hidden";
        assertEquals(
                Arrays.asList("player", "viewer", "browser"),
                Suggestions.rank(eligible, counts, history, "site"));
        assertEquals(
                Arrays.asList("browser", "viewer", "player"),
                Suggestions.rank(eligible, counts, history, ""));
        assertEquals(
                Collections.emptyList(),
                Suggestions.rank(Arrays.asList("unused"), counts, history, "site"));
    }

    @Test
    public void siteKeyExcludesPathQueryAndFragmentAndSeparatesPorts() {
        Routing one =
                new Routing("https://example.invalid:123/a?secret=x#part", null, null, null, 7);
        Routing two = new Routing("https://example.invalid:123/b", null, null, null, 7);
        assertEquals(Suggestions.key(one.origin), Suggestions.key(two.origin));
        assertFalse(Suggestions.key(one.origin).contains("example"));
        assertNotEquals(
                Suggestions.key(one.origin), Suggestions.key("https://example.invalid:456"));
        assertEquals("", Suggestions.key(""));
    }
}
