package com.aboutmycode.betteropenwith;

import java.io.*;
import java.net.*;
import java.util.regex.*;

/** Read only the confirmed resource. Reject redirects and inconsistent or unbounded responses. */
final class VideoSource {
    private static final Pattern RANGE = Pattern.compile("bytes (\\d+)-(\\d+)/(\\d+)");
    private final URL url;
    private final String originalLink;
    final String mime;
    final String filename;
    private String etag;
    volatile long length;
    private byte[] prefix;
    private int buffered;
    final StreamReport report;
    File cached;

    boolean matchesCopy(String link, String type) {
        return cached != null
                && link.equals(originalLink)
                && mime.equals(type)
                && length > 0
                && cached.isFile()
                && cached.length() == length;
    }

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
                report.failure = "Requires a complete file with known size up to 4 GiB";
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
            String tag = connection.getHeaderField("ETag");
            try (OutputStream output = new FileOutputStream(cached)) {
                if (!copy(connection, output, progress, 0)) {
                    long done = report.bytes.get();
                    if (done == 0 || tag == null || !tag.matches("\"[!#-~]*\""))
                        throw new EOFException();
                    connection.disconnect();
                    progress.update(done, length);
                    connection = connect();
                    connection.setRequestProperty("Range", "bytes=" + done + "-" + (length - 1));
                    connection.setRequestProperty("If-Range", tag);
                    validate(connection, 206);
                    String expected = "bytes " + done + "-" + (length - 1) + "/" + length;
                    String remaining = connection.getHeaderField("Content-Length");
                    if (!tag.equals(connection.getHeaderField("ETag"))
                            || !expected.equals(connection.getHeaderField("Content-Range"))
                            || remaining != null
                                    && !Long.toString(length - done).equals(remaining)) {
                        report.failure = "Cannot verify the remaining file";
                        throw new IOException();
                    }
                    if (!copy(connection, output, progress, done)) throw new EOFException();
                }
            }
            if (cached.length() != length) throw new IOException();
        } finally {
            connection.disconnect();
        }
    }

    // Only retry network reads. Disk errors and cancellation must propagate immediately.
    private boolean copy(
            HttpURLConnection connection, OutputStream output, Progress progress, long done)
            throws IOException {
        byte[] buffer = new byte[65536];
        try (InputStream input = connection.getInputStream()) {
            while (done < length) {
                int count;
                try {
                    count = input.read(buffer, 0, (int) Math.min(length - done, buffer.length));
                } catch (IOException interrupted) {
                    return false;
                }
                if (count <= 0) return false;
                output.write(buffer, 0, count);
                done += count;
                report.bytes.set(done);
                progress.update(done, length);
            }
            return true;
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
        if (type == null) return;
        String actual = type.split(";", 2)[0].trim().toLowerCase(java.util.Locale.US);
        if (mime.equals(actual)
                || actual.equals("application/octet-stream")
                || mime.startsWith("video/") && actual.startsWith("video/")
                || mime.equals("audio/wav") && actual.equals("audio/x-wav")
                || mime.equals("audio/flac") && actual.equals("audio/x-flac")
                || mime.equals("audio/mpeg") && actual.equals("audio/mp3")) return;
        report.failure = "Server returned a different file type";
        throw new IOException();
    }

    VideoSource(InputStream sample) throws IOException {
        originalLink = null;
        url = null;
        mime = "video/mp4";
        filename = "video.mp4";
        report = new StreamReport("Offline sample");
        prefix = new byte[65536];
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
        originalLink = link;
        report = new StreamReport("Online video");
        if (!url.getAuthority().equals(parsed.getRawAuthority())) throw new IOException();
        this.mime = mime;
        switch (mime) {
            case "audio/mpeg":
                filename = "audio.mp3";
                break;
            case "audio/mp4":
                filename = "audio.m4a";
                break;
            case "audio/flac":
            case "audio/wav":
            case "audio/aac":
            case "audio/ogg":
            case "audio/opus":
                filename = "audio." + mime.substring(6);
                break;
            case "image/jpeg":
                filename = "image.jpg";
                break;
            case "image/png":
            case "image/gif":
            case "image/webp":
            case "image/heic":
            case "image/avif":
                filename = "image." + mime.substring(6);
                break;
            case "application/pdf":
                filename = "document.pdf";
                break;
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
        prefix = new byte[65536];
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
