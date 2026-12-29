package com.aboutmycode.betteropenwith;

import static org.junit.Assert.*;

import org.junit.Test;

import java.io.IOException;
import java.net.URISyntaxException;

public class VideoSourceTest {
    @Test
    public void temporaryNamesUseTheConfirmedMediaType() throws Exception {
        String[][] cases = {
            {"audio/mpeg", "audio.mp3"},
            {"audio/wav", "audio.wav"},
            {"audio/flac", "audio.flac"},
            {"image/jpeg", "image.jpg"},
            {"image/png", "image.png"},
            {"application/pdf", "document.pdf"}
        };
        for (String[] c : cases) {
            assertEquals(
                    c[1],
                    new VideoSource("https://example.org/secret?token=private", c[0]).filename);
        }
    }

    @Test
    public void originAndFilenameExcludeSecrets() throws Exception {
        VideoSource source =
                new VideoSource(
                        "https://example.org:8080/private/movie.mp4?token=secret#part",
                        "video/mp4");
        assertEquals("https://example.org:8080", source.origin());
        assertEquals("video.mp4", source.filename);
    }

    @Test
    public void rejectsUnexpectedSchemesCredentialsAndInvalidHosts() {
        for (String link :
                new String[] {
                    "file:///test.mp4",
                    "ftp://example.org/test.mp4",
                    "http://username:secret@example.org/x",
                    "https://host:70000/video",
                    "https://example.org\\@other/video",
                    "http:///video.mp4",
                    "https://host/%ZZ"
                }) {
            try {
                new VideoSource(link, "video/mp4");
                fail("Unexpected link accepted");
            } catch (IOException | URISyntaxException expected) {
                // Rejected before a request could be made.
            }
        }
    }

    @Test(expected = IOException.class)
    public void refusesPlaylist() throws Exception {
        new VideoSource("https://example.org/video.m3u8", "application/vnd.apple.mpegurl");
    }
}
