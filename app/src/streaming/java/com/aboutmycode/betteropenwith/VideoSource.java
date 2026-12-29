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
    File cached;

    void discard() {
        if (cached == null) return;
        report.removed = cached.delete() || !cached.exists();
        if (!report.removed) report.failure = "Cleanup pending until restart";
    }

    interface Progress {
        void update(long done, long total) throws IOException;
    }

    void download(File cache, Progress progress) throws IOException {
        File folder = new File(cache, "preview-video");
        if (!folder.isDirectory() && !folder.mkdir()) throw new IOException();
        HttpURLConnection connection = connect();
        try {
            validate(connection, 200);
            String size = connection.getHeaderField("Content-Length");
            length = size == null ? -1 : Long.parseLong(size);
            if (length <= 0
                    || length > (4L << 30)
                    || connection.getHeaderField("Content-Range") != null) {
                report.failure = "Requires a complete video with known size up to 4 GiB";
                throw new IOException();
            }
            if (folder.getUsableSpace() < length + (128L << 20)) {
                report.failure = "Insufficient free space";
                throw new IOException();
            }
            progress.update(0, length);
            cached =
                    File.createTempFile(
                            "preview-", filename.substring(filename.lastIndexOf('.')), folder);
            try (InputStream input = connection.getInputStream();
                    OutputStream output = new FileOutputStream(cached)) {
                long done = 0;
                while (done < length) {
                    int count = input.read(prefix, 0, (int) Math.min(length - done, prefix.length));
                    if (count < 0) throw new EOFException();
                    output.write(prefix, 0, count);
                    done += count;
                    report.bytes.set(done);
                    progress.update(done, length);
                }
            }
            if (cached.length() != length) throw new IOException();
        } finally {
            connection.disconnect();
        }
    }

    private HttpURLConnection connect() throws IOException {
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(15000);
        connection.setUseCaches(false);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept-Encoding", "identity");
        return connection;
    }

    private void validate(HttpURLConnection connection, int expected) throws IOException {
        int status = connection.getResponseCode();
        if (status != expected) {
            report.failure = "HTTP " + status + " (expected " + expected + ")";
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
    }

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
        HttpURLConnection connection = connect();
        try {
            connection.setRequestProperty("Range", "bytes=" + start + "-" + end);
            if (etag != null) connection.setRequestProperty("If-Range", etag);
            validate(connection, 206);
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
