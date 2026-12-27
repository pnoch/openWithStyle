package com.aboutmycode.betteropenwith;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLEncoder;
import java.util.Locale;

/** Only substitute into a custom app's path or query. Never interpret an intent URI. */
final class Shortcut {
    static final String TOKEN = "{url}";

    static boolean valid(String template) {
        int marker = template.indexOf(TOKEN);
        if (template.length() > 512 || marker < 1 || marker != template.lastIndexOf(TOKEN))
            return false;
        try {
            URI parsed = URI.create(template.replace(TOKEN, "placeholder"));
            String scheme = parsed.getScheme();
            if (scheme == null
                    || parsed.getRawAuthority() == null
                    || parsed.getRawUserInfo() != null
                    || parsed.getFragment() != null) return false;
            if (scheme.toLowerCase(Locale.US)
                    .matches(
                            "https?|file|content|android.resource|intent|javascript|data|blob|about|tel|sms|mailto|rtsp|rtsps|rtmp"))
                return false;
            int end = scheme.length() + 3 + parsed.getRawAuthority().length();
            return marker > end
                    && (template.charAt(marker - 1) == '/' || template.charAt(marker - 1) == '=');
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    static String expand(String template, String raw) {
        if (!valid(template)) throw new IllegalArgumentException("Invalid shortcut");
        try {
            return template.replace(
                    TOKEN, URLEncoder.encode(raw, "UTF-8").replace("+", "%20").replace("*", "%2A"));
        } catch (UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }
}
