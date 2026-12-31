package com.aboutmycode.betteropenwith;

import android.content.Context;
import android.content.SharedPreferences;

import java.math.BigInteger;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** Device-only, opt-in history. Each type retains at most 64 origin hash/package pairs. */
final class Suggestions {
    static final String DESCRIPTION =
            "Uses app counts for this type and up to 64 local site hashes with app names. Turn off"
                    + " to erase site history.";
    static final String FOCUS =
            "Keep pinned and previously used apps, the current default and system entries. Options"
                    + " → Show all once reveals other eligible apps.";
    private final SharedPreferences prefs;
    private final String group;

    Suggestions(Context context, String group) {
        prefs = context.getSharedPreferences("suggestions", Context.MODE_PRIVATE);
        this.group = group;
    }

    boolean enabled() {
        return prefs.contains(group);
    }

    int historyCount() {
        String history = prefs.getString(group, "");
        return history.isEmpty() ? 0 : history.split(",").length;
    }

    void clearHistory() {
        if (enabled()) prefs.edit().putString(group, "").apply();
    }

    void toggle() {
        if (enabled()) prefs.edit().remove(group).apply();
        else prefs.edit().putString(group, "").apply();
    }

    static String key(String origin) {
        if (origin.isEmpty()) return "";
        try {
            byte[] hash =
                    MessageDigest.getInstance("SHA-256")
                            .digest(origin.getBytes(Charset.forName("UTF-8")));
            return new BigInteger(1, hash).toString(16);
        } catch (NoSuchAlgorithmException unavailable) {
            return "";
        }
    }

    void record(String origin, String pkg) {
        if (!enabled()) return;
        String site = key(origin);
        if (site.isEmpty()) return;
        String history = site + ":" + pkg + "," + prefs.getString(group, "");
        int end = -1;
        for (int i = 0; i < 64; i++) {
            end = history.indexOf(',', end + 1);
            if (end < 0) break;
        }
        prefs.edit().putString(group, end < 0 ? history : history.substring(0, end)).apply();
    }

    List<String> forPage(String origin, List<String> visible, Choices choices) {
        Map<String, Long> counts = new HashMap<>();
        for (String app : visible)
            if (!choices.flag("fav:" + app)) counts.put(app, choices.uses(app));
        return rank(visible, counts, prefs.getString(group, ""), key(origin));
    }

    static List<String> rank(
            List<String> eligible, Map<String, Long> counts, String history, String site) {
        Map<String, Integer> visits = new HashMap<>();
        List<String> result = new ArrayList<>();
        List<String> records = Arrays.asList(history.split(","));
        for (String app : eligible) {
            if (!counts.containsKey(app) || counts.get(app) <= 0) continue;
            result.add(app);
            visits.put(app, site.isEmpty() ? 0 : Collections.frequency(records, site + ":" + app));
        }
        Collections.sort(
                result,
                (a, b) -> {
                    int bySite = visits.get(b).compareTo(visits.get(a));
                    return bySite != 0 ? bySite : counts.get(b).compareTo(counts.get(a));
                });
        return result.subList(0, Math.min(3, result.size()));
    }
}
