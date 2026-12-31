package com.aboutmycode.betteropenwith;

import static org.junit.Assert.*;

import org.json.*;
import org.junit.Test;

import java.util.*;

public class BackupTest {
    @Test
    public void settingsRoundTripWithNumericTypes() throws Exception {
        Map<String, Object> input = new HashMap<>();
        input.put("theme", 6);
        input.put("Video/wide:iconGrid", true);
        input.put("Video/wide:radius", 4);
        input.put("Video/opacity", 2);
        input.put("Video/dimming", 4);
        input.put("Video/labelSize", 2);
        input.put("Video/labelLines", 3);
        input.put("accent", "33aaff");
        input.put("Video/name:example.app", "Stream");
        input.put("Video/spacing", 2);
        input.put("Video/separateWide", true);
        input.put("Video/wide:spacing", 0);
        input.put("Video/wide:grid", false);
        input.put("Video/wide:columns", 9);
        input.put("Video/wide:width", 3);
        input.put("Video/position", 2);
        input.put("Video/tileHeight", 0);
        input.put("Video/clearTiles", true);
        input.put("Video/iconFavorites", true);
        input.put("Video/slim", true);
        input.put("Downloads/target", "example.downloader");
        input.put("Video/grid", false);
        input.put("Video/favoriteOrder", "a.player,b.player");
        input.put("Links/focusWeb", true);
        input.put("Video/site:https://example.org:8080", "example.player");
        input.put("Video/siteList:https://example.org:8080", "example.player,example.browser");
        input.put("group:My players", "example.player,example.browser");
        input.put("shortcut:browser", "example.browser");
        input.put("shortcut:download", "example.downloader");
        input.put("Video/compact", true);
        input.put("Video/favoritesRow", true);
        input.put("Video/recentRow", true);
        input.put("Video/expandable", true);
        input.put("Video/sort", 4);
        input.put("Video/mode:example.app", 3);
        input.put("Video/count:example.app", 2L);
        input.put("Video/hidden:example.app", true);
        input.put("Audio/height", 0);
        input.put("Video/columns", 9);
        input.put("rules", "[]");
        assertEquals(input, Backup.decode(Backup.encode(input)));
    }

    @Test
    public void invalidSettingsNeverReachPreferences() {
        for (String entry :
                new String[] {
                    "\"theme\":7",
                    "\"Video/wide:iconGrid\":1",
                    "\"Video/radius\":5",
                    "\"Video/opacity\":3",
                    "\"Video/wide:dimming\":5",
                    "\"Video/labelSize\":3",
                    "\"Video/labelLines\":4",
                    "\"shortcut:browser\":\"a,b\"",
                    "\"shortcut:other\":\"a\"",
                    "\"group:\":\"a\"",
                    "\"group:Players\":\"a,\"",
                    "\"Video/site:https://example.org/token\":\"a\"",
                    "\"Video/site:https://user@example.org\":\"a\"",
                    "\"Video/site:file://example.org\":\"a\"",
                    "\"Video/siteList:https://example.org/token\":\"a\"",
                    "\"Video/siteList:https://example.org:\":\"a\"",
                    "\"Video/siteList:https://user@example.org\":\"a\"",
                    "\"Video/siteList:https://example.org\":\"\"",
                    "\"accent\":\"BAD\"",
                    "\"Video/name:example.app\":42",
                    "\"Video/spacing\":3",
                    "\"Video/wide:width\":4",
                    "\"Video/wide:position\":3",
                    "\"Video/wide:target\":\"example.app\"",
                    "\"Video/wide:preview\":2",
                    "\"Video/separateWide\":1",
                    "\"Video/tileHeight\":-1",
                    "\"Video/slim\":1",
                    "\"Video/grid\":1",
                    "\"Links/focusWeb\":1",
                    "\"Video/favoriteOrder\":\"example.app,\"",
                    "\"Video/compact\":1",
                    "\"Video/favoritesRow\":0",
                    "\"Video/sort\":5",
                    "\"Video/mode:example.app\":5",
                    "\"Video/size\":-1",
                    "\"Video/columns\":10",
                    "\"Video/delay\":31",
                    "\"rules\":[{}]",
                    "\"unknown\":true",
                    "\"rules\":[{\"action\":1,\"apps\":\"a.b\"}]"
                }) {
            assertThrows(
                    Exception.class,
                    () -> Backup.decode("{\"version\":1,\"settings\":{" + entry + "}}"));
        }
    }

    @Test
    public void backupSummaryCountsRestorableItems() {
        Map<String, Object> input = new HashMap<>();
        input.put("rules", "[{},{}]");
        input.put("Video/site:https://example.org", "example.player");
        input.put("Video/siteList:https://example.net", "example.player,example.browser");
        input.put("Video/name:example.app", "Stream");
        input.put("group:Players", "example.player");
        input.put("shortcut:browser", "example.browser");
        input.put("theme", 2);
        input.put("Video/grid", false);
        assertEquals(
                "2 rules, 2 website preferences, 1 renamed app, 1 group, 1 shortcut",
                Backup.describe(input));
    }

    @Test
    public void individualRulesValidateStrictly() throws Exception {
        JSONObject rule =
                new JSONObject()
                        .put("name", "LAN")
                        .put("source", "")
                        .put("scope", 0)
                        .put("fallback", false)
                        .put("host", "192.168.1.0/24")
                        .put("pattern", "")
                        .put("ext", "mp4")
                        .put("mime", "")
                        .put("action", 2)
                        .put("apps", "example.player");
        assertEquals(rule.toString(), Backup.parseRule(rule.toString()).toString());
        assertThrows(
                Exception.class,
                () -> Backup.parseRule(rule.put("host", "192.168.1.0/33").toString()));
        rule.put("host", "192.168.1.0/24").put("secret", "value");
        assertThrows(Exception.class, () -> Backup.parseRule(rule.toString()));
    }
}
