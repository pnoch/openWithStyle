package com.aboutmycode.betteropenwith;

import static org.junit.Assert.*;

import org.junit.Test;

public class RoutingTest {
    @Test
    public void websiteDefaultsUseOnlyExactWebOrigins() {
        assertEquals(
                "https://example.org:8040",
                new Routing("https://EXAMPLE.org:8040/x/y.mp4?k=a#b", null, null, null, 7).origin);
        assertEquals(
                "http://example.org",
                new Routing("http://example.org/x", null, null, null, 7).origin);
        assertEquals("", new Routing("content://example.org/x", null, null, null, 7).origin);
        assertEquals(
                "", new Routing("http://user:secret@example.org/x", null, null, null, 7).origin);
    }

    @Test
    public void githubTagsArePagesEvenWhenTheTagLooksLikeAFile() {
        String base = "https://github.com/pnoch/openWithStyle/releases/";
        for (String tag :
                new String[] {"v2.0.0-test17", "v1.2.apk", "beta/demo.mp4", "x.zip?x=1#assets"}) {
            Routing page = new Routing(base + "tag/" + tag, null, null, null, 7);
            assertEquals(tag, "Links", page.group);
            assertEquals(tag, "", page.ext);
            assertEquals(tag, "", page.mime);
        }
        assertEquals(
                "Downloads",
                new Routing(base + "download/v1.0/file.apk", null, null, null, 7).group);
        assertEquals(
                "Downloads",
                new Routing("https://example.org/a/b/releases/tag/file.apk", null, null, null, 7)
                        .group);
    }

    @Test
    public void downloadsHaveTheirOwnPreferencesOnlyForWebPaths() {
        for (String ext :
                "apk xapk apkm apks zip rar 7z tar gz pdf docx xlsx pptx iso img exe msi dmg torrent"
                        .split(" ")) {
            String path = "/releases/v2.0.0/file.name.2.0." + ext + "?a=.mp4#x";
            Routing download = new Routing("https://example.org" + path, null, null, null, 7);
            assertEquals(ext, "Downloads", download.group);
            assertFalse(ext, download.mime.isEmpty());
            assertNotEquals("Downloads", new Routing("file://" + path, null, null, null, 22).group);
        }
        assertEquals(
                "Links",
                new Routing("https://example.org/a.apk/view?url=.apk", null, null, null, 7).group);
        assertEquals(
                "Downloads",
                new Routing(
                                "http://example.org/App.APK",
                                "application/octet-stream",
                                null,
                                null,
                                22)
                        .group);
        assertEquals(
                "Video",
                new Routing("http://example.org/archive.zip/video.mp4", null, null, null, 4).group);
    }

    @Test
    public void offlineNetworkScope() {
        for (String host :
                new String[] {
                    "172.16.0.1",
                    "172.31.255.255",
                    "192.168.1.1",
                    "10.0.0.1",
                    "localhost",
                    "nas.local",
                    "127.0.0.1",
                    "[::1]",
                    "[fd01::2]",
                    "[fe80::1]"
                })
            assertEquals(
                    host, 1, new Routing("https://" + host + ":90/a", null, null, null, 7).scope);
        for (String host :
                new String[] {
                    "172.15.0.1",
                    "172.32.0.1",
                    "192.168.0.1.example.com",
                    "nas.local.example.org",
                    "[2001:db8::1]"
                })
            assertEquals(host, 2, new Routing("https://" + host + "/", null, null, null, 7).scope);
        assertEquals(0, new Routing("content://localhost/file", null, null, null, 7).scope);
    }

    @Test
    public void temporaryExpiryBoundary() {
        assertTrue(Choices.active(100, 101));
        assertFalse(Choices.active(100, 100));
        assertTrue(Choices.active(100, 100 + 4 * 3600000L));
        assertFalse(Choices.active(100, 101 + 4 * 3600000L));
        assertEquals(240, Choices.MAX_TEMPORARY_MINUTES);
    }

    @Test
    public void rulesMatchLiteralRangesWithoutNameResolution() {
        Routing lan = new Routing("http://192.168.1.20:8080/a.mp4", null, null, null, 7);
        assertTrue(lan.matches("", false, "192.168.1.0/24", "", "", ""));
        assertTrue(lan.matches("", false, "192.168.1.20/32", "", "", ""));
        assertFalse(lan.matches("", false, "192.168.2.0/24", "", "", ""));
        assertFalse(lan.matches("", false, "192.168.1.0/33", "", "", ""));
        assertFalse(lan.matches("", false, "999.168.1.0/24", "", "", ""));
        Routing v6 = new Routing("https://[fd01::2]:8443/x", null, null, null, 7);
        assertTrue(v6.matches("", false, "[fd00::]/8", "", "", ""));
        assertFalse(v6.matches("", false, "[fe80::]/10", "", "", ""));
        assertFalse(v6.matches("", false, "fd00::/8", "", "", ""));
        Routing hostname = new Routing("https://example.org/a", null, null, null, 7);
        assertFalse(hostname.matches("", false, "example.org/24", "", "", ""));
        assertTrue(Routing.validHostRule("192.168.1.0/24"));
        assertTrue(Routing.validHostRule("[fd00::]/8"));
        assertTrue(Routing.validHostRule("example.org:8443"));
        assertFalse(Routing.validHostRule("192.168.1.0/24:80"));
        assertFalse(Routing.validHostRule("example.org/24"));
    }

    @Test
    public void rangeCoverageHandlesPrefixesAndPorts() {
        assertTrue(Routing.hostCovers("192.168.0.0/16", "192.168.1.0/24"));
        assertTrue(Routing.hostCovers("192.168.1.0/24", "192.168.1.20"));
        assertTrue(Routing.hostCovers("192.168.1.0/24", "192.168.1.20:8080"));
        assertFalse(Routing.hostCovers("192.168.1.0/24", "192.168.2.0/24"));
        assertFalse(Routing.hostCovers("192.168.1.0/24", "192.168.1.20/33"));
        assertTrue(Routing.hostCovers("[fd00::]/8", "[fd01::]/16"));
        assertFalse(Routing.hostCovers("[fd00::]/8", "fd01::/16"));
    }

    final String url = "http://10.0.0.8:8080/a.MP4?k=%2B&k=a+b.jpg#x";
    final Routing item = new Routing(url, null, null, null, 7);

    @Test
    public void filenamePreviewNeverIncludesServerOrParent() {
        assertEquals("a.MP4", item.filename);
        assertEquals("", new Routing("http://example.org", null, null, null, 7).filename);
        assertEquals(
                "a b.mp4",
                new Routing("http://example.org/private/a%20b.mp4?t=private", null, null, null, 7)
                        .filename);
    }

    @Test
    public void queryCannotOverrideExtension() {
        assertEquals("mp4", item.ext);
        assertEquals("video/mp4", item.mime);
        assertEquals("Video", item.group);
        assertEquals("10.0.0.8:8080/a.MP4", item.preview);
        assertEquals(
                "Links", new Routing("https://example.org/?file=a.mp4", null, null, null, 7).group);
    }

    @Test
    public void exactHostAndPort() {
        assertTrue(item.matches("", false, "10.0.0.8:8080", "http://*/a.*", "mp4", "video/*"));
        assertFalse(item.matches("", false, "10.0.0.8:80", "", "", ""));
        assertFalse(item.matches("", false, "10.0.0", "", "", ""));
        assertFalse(item.matches("", false, "", "*jpg*", "", ""));
        assertFalse(item.matches("", false, "", "", "mp4", "audio/*"));
    }

    @Test
    public void unknownSourceNeedsOptInAndAnotherCondition() {
        assertFalse(item.matches("app", false, "10.0.0.8", "", "", ""));
        assertFalse(item.matches("app", true, "", "", "", ""));
        assertTrue(item.matches("app", true, "10.0.0.8", "", "mp4", ""));
        Routing known = new Routing(url, null, null, "other", 7);
        assertFalse(known.matches("app", true, "10.0.0.8", "", "", ""));
        assertTrue(known.matches("other", false, "", "", "", ""));
    }

    @Test
    public void contentAndStreams() {
        assertEquals(
                "PDF",
                new Routing(
                                "content://downloads/34",
                                "application/octet-stream",
                                "File.PDF",
                                null,
                                1)
                        .group);
        assertEquals("Video", new Routing("rtsp://example.org/live", null, null, null, 5).group);
        assertEquals(
                "Video", new Routing("https://example.org/live.m3u8", null, null, null, 7).group);
        assertEquals(
                "Audio", new Routing("https://example.org/live", "audio/aac", null, null, 3).group);
        assertEquals("Archives", new Routing("file:///test.7z", null, null, null, 21).group);
        assertEquals("Images", new Routing("content://files/5", "image/jpeg", null, null, 6).group);
    }

    @Test
    public void opaqueQueryCannotBreakHostParsing() {
        Routing request =
                new Routing(
                        "http://user:pass@10.0.0.8:8000/v.mkv?opaque={value}", null, null, null, 7);
        assertEquals("10.0.0.8:8000/v.mkv", request.preview);
        assertEquals("video/x-matroska", request.mime);
    }

    @Test
    public void archiveAndDocumentVariants() {
        // Download URLs use the Downloads group. Local documents keep their own preferences.
        assertEquals("Word", new Routing("file:///file.docx", null, null, null, 22).group);
        assertEquals("Excel", new Routing("file:///file.xlsx", null, null, null, 22).group);
        assertEquals("Presentations", new Routing("file:///file.pptx", null, null, null, 22).group);
        assertEquals("APK", new Routing("file:///a.apk", null, null, null, 22).group);
        assertEquals(
                "Video", new Routing("https://example.org/file.webm", null, null, null, 7).group);
        assertEquals(
                "Video",
                new Routing("https://example.org/file.m3u8", "audio/x-mpegurl", null, null, 7)
                        .group);
    }
}
