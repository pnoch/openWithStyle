package com.aboutmycode.betteropenwith;

import static org.junit.Assert.*;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class ChoicesTest {
    @Test
    public void coverageRespectsPortsScopesAndWildcards() throws Exception {
        JSONObject broad = new JSONObject().put("host", "Example.org").put("mime", "video/*");
        JSONObject narrow =
                new JSONObject()
                        .put("host", "example.org:8443")
                        .put("mime", "video/mp4")
                        .put("scope", 2);
        assertTrue(Choices.covers(broad, narrow));
        assertFalse(Choices.covers(narrow, broad));
        assertFalse(Choices.covers(broad, narrow.put("host", "example.org.evil:8443")));
        narrow.put("host", "example.org:8443");
        assertFalse(Choices.covers(broad.put("scope", 1), narrow));
        assertFalse(
                Choices.covers(
                        broad.put("scope", 2).put("pattern", "*/A"), narrow.put("pattern", "*/a")));
    }

    @Test
    public void unknownCallerCanKeepLaterRuleReachable() throws Exception {
        JSONObject first = new JSONObject().put("source", "sender").put("fallback", true);
        JSONObject later =
                new JSONObject().put("source", "sender").put("fallback", true).put("ext", "mp4");
        assertFalse(Choices.covers(first, later));
        assertTrue(Choices.covers(first.put("ext", "MP4"), later));
        assertFalse(Choices.covers(first.put("fallback", false), later));
        assertFalse(Choices.covers(first, later.put("source", "other")));
    }

    @Test
    public void automaticColumnsLeaveRoomForLabelsAndRespectManualChoices() {
        assertEquals("10", Choices.COLUMNS[Choices.COLUMNS.length - 1]);
        assertEquals(4, Choices.columns(416, 0, 1));
        assertEquals(5, Choices.columns(416, 4, 1));
        assertEquals(3, Choices.columns(200, 6, 1));
        assertTrue(Choices.columns(416, 0, 1.5f) < 4);
    }

    @Test
    public void ruleWarningsDistinguishDuplicatesConflictsAndCoverage() throws Exception {
        JSONObject base =
                new JSONObject()
                        .put("name", "First")
                        .put("source", "")
                        .put("scope", 0)
                        .put("fallback", false)
                        .put("host", "192.168.1.0/24")
                        .put("pattern", "")
                        .put("ext", "mp4")
                        .put("mime", "")
                        .put("action", 2)
                        .put("apps", "a.player,b.browser");
        JSONObject duplicate =
                new JSONObject(base.toString())
                        .put("name", "Copy")
                        .put("apps", "b.browser,a.player");
        JSONObject other = new JSONObject(base.toString()).put("action", 1).put("apps", "a.player");
        JSONObject narrower =
                new JSONObject(base.toString()).put("ext", "").put("host", "192.168.1.0/24");
        JSONObject wider =
                new JSONObject(base.toString()).put("ext", "").put("host", "192.168.0.0/16");
        assertEquals("Duplicate of rule 1", Choices.ruleWarning(Arrays.asList(base, duplicate), 1));
        assertEquals(
                "Conflicts with rule 1 (first wins)",
                Choices.ruleWarning(Arrays.asList(base, other), 1));
        assertEquals("Covered by rule 1", Choices.ruleWarning(Arrays.asList(wider, narrower), 1));
        assertEquals("", Choices.ruleWarning(Arrays.asList(narrower, wider), 1));
        List<JSONObject> rules = Arrays.asList(base, duplicate, other);
        assertEquals(base, rules.get(0));
    }

    @Test
    public void missingOrHiddenAutomaticTargetNeverLaunchesAnotherApp() {
        assertFalse(Choices.auto("player", Arrays.asList("browser")));
        assertFalse(Choices.auto("player", Arrays.<String>asList()));
        assertFalse(Choices.auto("", Arrays.asList("")));
        assertTrue(Choices.auto("player", Arrays.asList("browser", "player")));
    }
}
