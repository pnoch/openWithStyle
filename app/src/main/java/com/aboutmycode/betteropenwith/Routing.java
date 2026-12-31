package com.aboutmycode.betteropenwith;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Derived metadata only. Never reconstruct the outgoing URI from these fields. */
final class Routing {
    static final String[] SCOPES = {"Any network or file", "LAN", "Internet"};
    final int scope;
    final String host, authority, origin, patternInput, ext, mime, group, preview, caller, filename;
    static final String[] TYPES = {
        "Other",
        "PDF",
        "Audio",
        "Audio",
        "Video",
        "Video",
        "Images",
        "Links",
        "Maps",
        "Books",
        "Text",
        "Email",
        "Calls",
        "Calendar",
        "Camera",
        "Torrents",
        "Word",
        "Excel",
        "Presentations",
        "HTML",
        "XML",
        "Archives",
        "Other",
        "APK",
        "Downloads"
    };

    Routing(String uri, String type, String displayName, String caller, int alias) {
        this.caller = caller;
        URI parsed;
        try {
            // Opaque query tokens can contain characters rejected by java.net.URI.
            parsed = new URI(uri == null ? "" : uri.split("[?#]", 2)[0]);
        } catch (URISyntaxException ignored) {
            parsed = URI.create("");
        }
        String scheme = lower(parsed.getScheme());
        host = lower(parsed.getHost());
        scope = !scheme.matches("https?") || host.isEmpty() ? 0 : local(host) ? 1 : 2;
        authority = host + (parsed.getPort() < 0 ? "" : ":" + parsed.getPort());
        // Do not derive automatic destinations from credentials or ambiguous authorities.
        origin =
                scope != 0
                                && parsed.getRawUserInfo() == null
                                && parsed.getPort() <= 65535
                                && authority.equalsIgnoreCase(parsed.getRawAuthority())
                        ? scheme + "://" + authority
                        : "";
        String path = parsed.getPath() == null ? "" : parsed.getPath();
        String name = displayName == null ? path.substring(path.lastIndexOf('/') + 1) : displayName;
        // A tag names a release page, even if it resembles a downloadable file.
        boolean releasePage =
                scope != 0
                        && host.equals("github.com")
                        && path.matches("/[^/]+/[^/]+/releases/tag/.+");
        ext =
                !releasePage && name.contains(".")
                        ? lower(name.substring(name.lastIndexOf('.') + 1))
                        : "";
        String supplied = lower(type).split(";", 2)[0].trim();
        boolean download =
                (scheme.equals("http") || scheme.equals("https"))
                        && !host.isEmpty()
                        && ext.matches(
                                "apk|xapk|apkm|apks|zip|rar|7z|tar|gz|pdf|docx|xlsx|pptx|iso|img|exe|msi|dmg|torrent");
        String inferred = download ? downloadType(ext) : infer(ext);
        mime =
                supplied.isEmpty()
                                || supplied.equals("application/octet-stream")
                                || supplied.equals("*/*")
                        ? (inferred.isEmpty() ? supplied : inferred)
                        : supplied;
        boolean network = scheme.matches("https?|rtsps?|rtmp");
        patternInput =
                (scheme.isEmpty() ? "" : scheme + "://")
                        + authority
                        + (parsed.getRawPath() == null ? "" : parsed.getRawPath());
        preview = network ? authority + path : name;
        filename = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
        group = releasePage ? "Links" : download ? "Downloads" : classify(alias, scheme);
    }

    private static boolean local(String host) {
        String h = host.replaceFirst("\\.$", "");
        if (h.equals("localhost") || h.endsWith(".localhost") || h.endsWith(".local")) return true;
        // Only numeric IPv6 literals reach InetAddress. Never resolve a hostname.
        if (h.startsWith("[") && h.endsWith("]")) {
            String literal = h.substring(1, h.length() - 1).split("%", 2)[0];
            if (!literal.contains(":") || !literal.matches("[a-f0-9:.]+")) return false;
            try {
                java.net.InetAddress ip = java.net.InetAddress.getByName(literal);
                return ip.isLoopbackAddress()
                        || ip.isLinkLocalAddress()
                        || ip.isSiteLocalAddress()
                        || (ip.getAddress().length == 16 && (ip.getAddress()[0] & 254) == 252);
            } catch (java.net.UnknownHostException invalid) {
                return false;
            }
        }
        if (!h.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) return false;
        String[] bytes = h.split("\\.");
        int a = Integer.parseInt(bytes[0]), b = Integer.parseInt(bytes[1]);
        return a == 10
                || a == 127
                || a == 169 && b == 254
                || a == 192 && b == 168
                || a == 172 && b >= 16 && b <= 31;
    }

    static String lower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.US);
    }

    private static final class Range {
        final byte[] network;
        final int prefix;

        Range(byte[] network, int prefix) {
            this.network = network;
            this.prefix = prefix;
        }

        boolean contains(byte[] address) {
            if (address == null || address.length != network.length) return false;
            int full = prefix / 8, bits = prefix % 8;
            for (int i = 0; i < full; i++) if (address[i] != network[i]) return false;
            if (bits == 0) return true;
            int mask = 0xff << (8 - bits);
            return (address[full] & mask) == (network[full] & mask);
        }
    }

    private static Range range(String value) {
        int slash = value.indexOf('/');
        if (slash <= 0 || slash != value.lastIndexOf('/')) return null;
        String bits = value.substring(slash + 1);
        if (!bits.matches("[0-9]{1,3}")) return null;
        byte[] address = literalAddress(value.substring(0, slash));
        if (address == null) return null;
        int prefix = Integer.parseInt(bits);
        if (prefix > (address.length == 4 ? 32 : 128)) return null;
        return new Range(address, prefix);
    }

    private static byte[] literalAddress(String host) {
        if (host == null || host.isEmpty()) return null;
        if (host.startsWith("[") && host.endsWith("]")) {
            String literal = host.substring(1, host.length() - 1).toLowerCase(Locale.US);
            if (!literal.contains(":") || !literal.matches("[a-f0-9:.]+")) return null;
            try {
                byte[] address = InetAddress.getByName(literal).getAddress();
                return address.length == 16 ? address : null;
            } catch (Exception invalid) {
                return null;
            }
        }
        if (!host.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) return null;
        String[] parts = host.split("\\.");
        byte[] address = new byte[4];
        for (int i = 0; i < 4; i++) {
            int n = Integer.parseInt(parts[i]);
            if (n > 255) return null;
            address[i] = (byte) n;
        }
        return address;
    }

    private static String literalHost(String value) {
        if (value.startsWith("[")) {
            int end = value.indexOf(']');
            if (end < 0) return null;
            String tail = value.substring(end + 1);
            if (!tail.isEmpty() && !tail.matches(":[0-9]+")) return null;
            return value.substring(0, end + 1);
        }
        int colon = value.indexOf(':');
        if (colon >= 0) {
            if (!value.substring(colon + 1).matches("[0-9]+")) return null;
            value = value.substring(0, colon);
        }
        return literalAddress(value) == null ? null : value;
    }

    static boolean validHostRule(String value) {
        if (value.isEmpty()) return true;
        if (value.length() > 512 || value.contains("://") || value.matches(".*\\s.*")) return false;
        return !value.contains("/") || range(value) != null;
    }

    static boolean hostCovers(String broad, String narrow) {
        if (broad.isEmpty()) return true;
        if (narrow.isEmpty()) return false;
        if (broad.equalsIgnoreCase(narrow)) return true;
        Range parent = range(broad);
        if (parent != null) {
            Range child = range(narrow);
            if (child != null)
                return parent.network.length == child.network.length
                        && child.prefix >= parent.prefix
                        && parent.contains(child.network);
            return parent.contains(literalAddress(literalHost(narrow)));
        }
        if (range(narrow) != null) return false;
        return narrow.regionMatches(true, 0, broad + ":", 0, broad.length() + 1)
                && narrow.substring(broad.length() + 1).matches("[0-9]+")
                && (!broad.contains(":") || broad.endsWith("]"));
    }

    private static boolean hostMatches(String rule, String host, String authority) {
        if (rule.isEmpty()) return true;
        if (rule.contains("/")) {
            Range range = range(rule);
            return range != null && range.contains(literalAddress(host));
        }
        return rule.equalsIgnoreCase(host) || rule.equalsIgnoreCase(authority);
    }

    private static String downloadType(String ext) {
        switch (ext) {
            case "apkm":
            case "apks":
            case "xapk":
                return "application/zip";
            case "iso":
                return "application/x-iso9660-image";
            case "img":
                return "application/octet-stream";
            case "exe":
                return "application/vnd.microsoft.portable-executable";
            case "msi":
                return "application/x-msi";
            case "dmg":
                return "application/x-apple-diskimage";
            case "torrent":
                return "application/x-bittorrent";
            default:
                return infer(ext);
        }
    }

    static String infer(String ext) {
        switch (ext) {
            case "mp4":
            case "m4v":
                return "video/mp4";
            case "mkv":
                return "video/x-matroska";
            case "webm":
                return "video/webm";
            case "avi":
                return "video/x-msvideo";
            case "mov":
                return "video/quicktime";
            case "ts":
                return "video/mp2t";
            case "mpg":
            case "mpeg":
                return "video/mpeg";
            case "m3u8":
                return "application/vnd.apple.mpegurl";
            case "mpd":
                return "application/dash+xml";
            case "m3u":
                return "audio/x-mpegurl";
            case "mp3":
                return "audio/mpeg";
            case "m4a":
                return "audio/mp4";
            case "aac":
            case "wav":
            case "flac":
            case "ogg":
            case "opus":
                return "audio/" + ext;
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
            case "gif":
            case "webp":
            case "heic":
            case "avif":
                return "image/" + ext;
            case "pdf":
            case "zip":
                return "application/" + ext;
            case "rar":
                return "application/vnd.rar";
            case "7z":
                return "application/x-7z-compressed";
            case "gz":
                return "application/gzip";
            case "tar":
                return "application/x-tar";
            case "apk":
                return "application/vnd.android.package-archive";
            case "doc":
                return "application/msword";
            case "xls":
                return "application/vnd.ms-excel";
            case "ppt":
                return "application/vnd.ms-powerpoint";
            case "docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xlsx":
                return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "pptx":
                return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            default:
                return "";
        }
    }

    private String classify(int alias, String scheme) {
        if (ext.equals("m3u8") && mime.endsWith("mpegurl")) return "Video";
        if (mime.startsWith("video/")
                || mime.equals("application/dash+xml")
                || mime.startsWith("application/") && mime.endsWith("mpegurl")) return "Video";
        if (mime.startsWith("audio/")) return "Audio";
        if (mime.startsWith("image/")) return "Images";
        if (mime.equals("application/pdf")) return "PDF";
        if (mime.endsWith("package-archive")) return "APK";
        if (mime.contains("zip")
                || mime.contains("rar")
                || mime.endsWith("x-tar")
                || mime.contains("7z-")) return "Archives";
        if (mime.contains("word")) return "Word";
        if (mime.contains("excel") || mime.contains("spreadsheet")) return "Excel";
        if (mime.contains("powerpoint") || mime.contains("presentation")) return "Presentations";
        if (scheme.startsWith("rts") || scheme.equals("rtmp")) return "Video";
        if (alias == 22 && scheme.startsWith("http")) return "Links";
        return TYPES[alias >= 0 && alias < TYPES.length ? alias : 0];
    }

    boolean matches(
            String source,
            boolean fallback,
            String server,
            String pattern,
            String extension,
            String type) {
        if (!source.isEmpty() && !source.equals(caller)) {
            if (caller != null
                    || !fallback
                    || server.isEmpty()
                            && pattern.isEmpty()
                            && extension.isEmpty()
                            && type.isEmpty()) return false;
        }
        return hostMatches(server, host, authority)
                && (extension.isEmpty() || extension.equalsIgnoreCase(ext))
                && (type.isEmpty()
                        || type.equalsIgnoreCase(mime)
                        || type.endsWith("/*")
                                && mime.startsWith(lower(type.substring(0, type.length() - 1))))
                && (pattern.isEmpty() || glob(pattern, patternInput));
    }

    // Only '*' is special. User input is never executed as a regular expression.
    private static boolean glob(String pattern, String value) {
        int i = 0, j = 0, star = -1, restart = 0;
        while (i < value.length()) {
            if (j < pattern.length() && pattern.charAt(j) == '*') {
                star = j++;
                restart = i;
            } else if (j < pattern.length() && pattern.charAt(j) == value.charAt(i)) {
                i++;
                j++;
            } else if (star >= 0) {
                j = star + 1;
                i = ++restart;
            } else return false;
        }
        while (j < pattern.length() && pattern.charAt(j) == '*') j++;
        return j == pattern.length();
    }
}
