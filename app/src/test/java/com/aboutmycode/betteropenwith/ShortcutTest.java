package com.aboutmycode.betteropenwith;

import static org.junit.Assert.*;

import org.junit.Test;

public class ShortcutTest {
    @Test
    public void onlyCustomSchemesWithOneEncodedValue() {
        assertTrue(Shortcut.valid("sample-player://play?src={url}"));
        assertTrue(Shortcut.valid("sample://open/{url}"));
        for (String unsafe :
                new String[] {
                    "https://example.org/?q={url}",
                    "file:///a/{url}",
                    "content://a/{url}",
                    "intent://open?u={url}",
                    "javascript://open/{url}",
                    "a://{url}",
                    "custom://open",
                    "sample://play/{url}/{url}",
                    "custom://private@host/{url}",
                    "x://host/\n{url}"
                }) assertFalse(unsafe, Shortcut.valid(unsafe));
    }

    @Test
    public void signedLinkSurvivesOneDecode() throws Exception {
        String raw = "http://10.0.0.8:8181/a.mp4?x=%2F%3D&x=a+b&signature=fake%26#fragment";
        String link = Shortcut.expand("sample-player://play?src={url}", raw);
        assertFalse(link.contains("&"));
        assertEquals(raw, java.net.URLDecoder.decode(link.split("=", 2)[1], "UTF-8"));
    }
}
