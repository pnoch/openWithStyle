package com.aboutmycode.betteropenwith;

import java.io.*;
import java.net.*;
import java.util.regex.*;

/** Read only the confirmed resource. Reject redirects and inconsistent or unbounded responses. */
final class VideoSource {
    private static final Pattern RANGE = Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)");
    private final URL url;
    final String mime;
    final String filename;
    private String etag;
    long length;

    VideoSource(String link, String mime) throws IOException, URISyntaxException {
        URI parsed = new URI(link);
        if (!"http".equals(parsed.getScheme()) && !"https".equals(parsed.getScheme())
                || parsed.getHost() == null
                || parsed.getRawUserInfo() != null
                || parsed.getPort() == 0
                || parsed.getPort() > 65535
                || link.length() > 32768) throw new IOException();
        url = parsed.toURL();
        if (!url.getAuthority().equals(parsed.getRawAuthority())) throw new IOException();
        this.mime = mime;
        switch (mime) {
            case "video/mp4":
                filename = "video.mp4";
                break;
            case "video/webm":
                filename = "video.webm";
                break;
            case "video/x-matroska":
                filename = "video.mkv";
                break;
            default:
                throw new IOException();
        }
    }

    String origin() {
        return url.getProtocol() + "://" + url.getAuthority();
    }

    void probe() throws IOException {
        read(0, new byte[1], 1);
    }

    void read(long start, byte[] data, int count) throws IOException {
        long end = start + count - 1;
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        try {
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);
            connection.setUseCaches(false);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept-Encoding", "identity");
            connection.setRequestProperty("Range", "bytes=" + start + "-" + end);
            if (etag != null) connection.setRequestProperty("If-Range", etag);
            if (connection.getResponseCode() != 206) throw new IOException();
            String encoding = connection.getContentEncoding();
            if (encoding != null && !"identity".equalsIgnoreCase(encoding)) throw new IOException();
            String type = connection.getContentType();
            if (type != null
                    && !type.split(";", 2)[0]
                            .trim()
                            .matches("(?i)video/[^ ]+|application/octet-stream"))
                throw new IOException();
            Matcher range =
                    RANGE.matcher(String.valueOf(connection.getHeaderField("Content-Range")));
            if (!range.matches()
                    || Long.parseLong(range.group(1)) != start
                    || Long.parseLong(range.group(2)) != end) throw new IOException();
            long total = Long.parseLong(range.group(3));
            if (total <= end || length != 0 && length != total) throw new IOException();
            String tag = connection.getHeaderField("ETag");
            if (etag != null && !etag.equals(tag)) throw new IOException();
            if (length == 0) {
                length = total;
                if (tag != null && tag.startsWith("\"") && tag.endsWith("\"")) etag = tag;
            }
            try (DataInputStream in = new DataInputStream(connection.getInputStream())) {
                in.readFully(data, 0, count);
            }
        } catch (NumberFormatException invalid) {
            throw new IOException();
        } finally {
            connection.disconnect();
        }
    }
}
