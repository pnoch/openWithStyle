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
    private final byte[] prefix = new byte[65536];
    private int buffered;
    final StreamReport report;

    VideoSource(InputStream sample) throws IOException {
        url = null;
        mime = "video/mp4";
        filename = "video.mp4";
        report = new StreamReport("Offline sample");
        int n;
        while (buffered < prefix.length
                && (n = sample.read(prefix, buffered, prefix.length - buffered)) > 0) buffered += n;
        if (buffered == 0 || sample.read() != -1) throw new IOException();
        length = buffered;
    }

    VideoSource(String link, String mime) throws IOException, URISyntaxException {
        URI parsed = new URI(link);
        if (!"http".equals(parsed.getScheme()) && !"https".equals(parsed.getScheme())
                || parsed.getHost() == null
                || parsed.getRawUserInfo() != null
                || parsed.getPort() == 0
                || parsed.getPort() > 65535
                || link.length() > 32768) throw new IOException();
        url = parsed.toURL();
        report = new StreamReport("Online video");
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
        buffered = read(0, prefix, prefix.length);
    }

    int read(long start, byte[] data, int count) throws IOException {
        if (start < buffered) {
            int n = Math.min(count, buffered - (int) start);
            System.arraycopy(prefix, (int) start, data, 0, n);
            return n;
        }
        if (url == null) throw new EOFException();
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
            int status = connection.getResponseCode();
            if (status != 206) {
                report.failure = "HTTP " + status + " (expected 206)";
                throw new IOException();
            }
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
            if (!range.matches() || Long.parseLong(range.group(1)) != start)
                throw new IOException();
            long last = Long.parseLong(range.group(2));
            long total = Long.parseLong(range.group(3));
            if (last < start || last > end || total <= last || length != 0 && length != total)
                throw new IOException();
            int received = (int) (last - start + 1);
            // Bound request amplification if a server returns tiny ranges repeatedly.
            if (received < Math.min(count, 4096) && last != total - 1) throw new IOException();
            String tag = connection.getHeaderField("ETag");
            if (etag != null && !etag.equals(tag)) throw new IOException();
            if (length == 0) {
                length = total;
                if (tag != null && tag.startsWith("\"") && tag.endsWith("\"")) etag = tag;
            }
            try (DataInputStream in = new DataInputStream(connection.getInputStream())) {
                in.readFully(data, 0, received);
            }
            report.ranges.incrementAndGet();
            return received;
        } catch (NumberFormatException invalid) {
            throw new IOException();
        } finally {
            connection.disconnect();
        }
    }
}
