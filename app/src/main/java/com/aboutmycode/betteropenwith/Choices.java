package com.aboutmycode.betteropenwith;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.*;

final class Choices {
    static final int SMART = 4;
    static final int MAX_TEMPORARY_MINUTES = 240;
    static final String[] SORT = {"Name", "Most used", "Recent", "Manual", "Smart"};
    static final String[] ACTION = {"Always ask", "Open automatically", "Show selected apps only"};
    static final String[] SIZES = {"Small", "Medium", "Large"};
    static final String[] COLUMNS = {"Automatic", "2", "3", "4", "5", "6", "7", "8", "9", "10"};
    static final String[] HEIGHTS = {"Compact", "Balanced", "Tall"};
    static final String[] WIDTHS = {"Automatic", "80%", "90%", "100%"};
    static final String[] POSITIONS = {"Bottom", "Center", "Top"};
    static final String[] SPACING = {"Tight", "Standard", "Wide"};
    private static final List<String> LAYOUT_FLAGS =
            Arrays.asList(
                    "grid",
                    "compact",
                    "favoritesRow",
                    "recentRow",
                    "expandable",
                    "iconFavorites",
                    "clearTiles",
                    "slim",
                    "iconGrid");
    private static final List<String> DIMENSIONS =
            Arrays.asList(
                    "columns",
                    "height",
                    "size",
                    "spacing",
                    "tileHeight",
                    "width",
                    "position",
                    "labelSize",
                    "labelLines",
                    "radius",
                    "opacity",
                    "dimming");
    static final String[] PREVIEWS = {"Off", "Filename only", "Host and path"};
    static final String[] THEMES = {
        "System",
        "Light",
        "Dark",
        "AMOLED black",
        "HarmonyOS style",
        "HarmonyOS light",
        "HarmonyOS dark"
    };
    static final String[] RADII = {"Automatic", "Square", "16 dp", "24 dp", "32 dp"};
    static final String[] OPACITY = {"100%", "95%", "85%"};
    static final String[] DIMMING = {"Automatic", "Off", "25%", "45%", "65%"};
    static final String[] LINES = {"Automatic", "1", "2", "3"};
    private static final List<String> APPEARANCE =
            Arrays.asList("radius", "opacity", "dimming", "labelLines", "labelSize", "iconGrid");

    void resetAppearance() {
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : APPEARANCE) edit.remove(layoutKey(key));
        edit.apply();
    }

    void resetLayout() {
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : new ArrayList<>(prefs.getAll().keySet())) {
            if (!key.startsWith(prefix)) continue;
            String field = key.substring(prefix.length());
            if (field.equals("separateWide")) edit.remove(key);
            else if (field.startsWith("wide:")) {
                if (layoutField(field.substring(5))) edit.remove(key);
            } else if (layoutField(field)) edit.remove(key);
        }
        edit.apply();
    }

    void resetAppChoices() {
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : new ArrayList<>(prefs.getAll().keySet())) {
            if (!key.startsWith(prefix)) continue;
            String field = key.substring(prefix.length());
            if (field.equals("separateWide") || field.startsWith("wide:") || layoutField(field))
                continue;
            edit.remove(key);
        }
        edit.apply();
        temporary.edit().remove(prefix).remove(prefix + "until").apply();
    }

    int usageCount() {
        int count = 0;
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet())
            if (entry.getKey().startsWith(prefix + "count:")
                    && entry.getValue() instanceof Number
                    && ((Number) entry.getValue()).longValue() > 0) count++;
        return count;
    }

    void clearUsage() {
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : new ArrayList<>(prefs.getAll().keySet()))
            if (key.startsWith(prefix + "count:") || key.startsWith(prefix + "time:"))
                edit.remove(key);
        edit.apply();
    }

    static boolean validName(String name) {
        return !name.trim().isEmpty()
                && name.length() <= 40
                && !name.matches("(?s).*[\\p{Cc}\\p{Zl}\\p{Zp}\\u202a-\\u202e\\u2066-\\u2069].*");
    }

    final SharedPreferences prefs;
    private final SharedPreferences temporary;
    final String prefix;
    final boolean wideWindow;
    private final boolean wideLayout;
    final List<String> order = new ArrayList<>();
    private final List<String> favoriteOrder = new ArrayList<>();
    final Suggestions suggestions;
    final List<JSONObject> rules = new ArrayList<>();
    static final String BROWSER = "shortcut:browser", DOWNLOAD = "shortcut:download";

    Choices(Context context, String group) {
        prefs = context.getSharedPreferences("selector", Context.MODE_PRIVATE);
        temporary = context.getSharedPreferences("temporary", Context.MODE_PRIVATE);
        prefix = group + "/";
        suggestions = new Suggestions(context, group);
        String pinned = prefs.getString(prefix + "favoriteOrder", "");
        if (!pinned.isEmpty()) favoriteOrder.addAll(Arrays.asList(pinned.split(",")));
        wideWindow =
                context.getResources().getConfiguration().screenWidthDp >= AdaptiveLayout.WIDE_DP;
        wideLayout = wideWindow && separateWide();
        String saved = prefs.getString(prefix + "order", "");
        if (!saved.isEmpty()) order.addAll(Arrays.asList(saved.split(",")));
        try {
            JSONArray all = new JSONArray(prefs.getString("rules", "[]"));
            for (int i = 0; i < all.length(); i++) rules.add(all.getJSONObject(i));
        } catch (JSONException ignored) {
            rules.clear();
        }
    }

    void saveRules() {
        prefs.edit().putString("rules", new JSONArray(rules).toString()).apply();
    }

    static int columns(int availableDp, int requested, float fontScale) {
        // Manual choices are stored as 1..6 for two through seven columns.
        int width = requested == 0 ? Math.round(90 * Math.max(1f, fontScale)) : 66;
        int fitting = Math.max(1, availableDp / width);
        return requested == 0 ? fitting : Math.min(requested + 1, fitting);
    }

    static boolean layoutField(String key) {
        return LAYOUT_FLAGS.contains(key) || DIMENSIONS.contains(key);
    }

    boolean separateWide() {
        return prefs.getBoolean(prefix + "separateWide", false);
    }

    String layoutKey(String name) {
        return wideLayout && layoutField(name) ? prefix + "wide:" + name : prefix + name;
    }

    void setSeparateWide(boolean separate) {
        SharedPreferences.Editor edit = prefs.edit();
        // Snapshot even implicit defaults so later phone edits cannot change the wide layout.
        String wide = prefix + "wide:";
        if (separate) {
            for (String key : LAYOUT_FLAGS) {
                if (!prefs.contains(wide + key)) edit.putBoolean(wide + key, flag(key));
            }
            for (String key : DIMENSIONS) {
                if (!prefs.contains(wide + key)) edit.putInt(wide + key, setting(key));
            }
        }
        edit.putBoolean(prefix + "separateWide", separate).apply();
    }

    boolean grid() {
        return flag("grid");
    }

    void switchLayout() {
        toggle("grid");
    }

    int setting(String name) {
        int fallback =
                name.equals("columns") || name.equals("width") || name.equals("position") ? 0 : 1;
        if (APPEARANCE.contains(name) && !name.equals("labelSize")) fallback = 0;
        if (name.equals("preview")) fallback = prefs.getBoolean("preview", false) ? 1 : 0;
        return prefs.getInt(layoutKey(name), fallback);
    }

    List<String> hidden() {
        List<String> result = new ArrayList<>();
        String start = prefix + "hidden:";
        for (String key : prefs.getAll().keySet())
            if (key.startsWith(start) && prefs.getBoolean(key, false))
                result.add(key.substring(start.length()));
        Collections.sort(result);
        return result;
    }

    void setFlags(Collection<String> pkgs, String flag, boolean value) {
        SharedPreferences.Editor edit = prefs.edit();
        for (String pkg : pkgs) {
            if (value) edit.putBoolean(prefix + flag + pkg, true);
            else edit.remove(prefix + flag + pkg);
        }
        edit.apply();
    }

    // Only warn when every match of later is also a match of earlier.
    static boolean covers(JSONObject earlier, JSONObject later) {
        int scope = earlier.optInt("scope");
        if (scope != 0 && scope != later.optInt("scope")) return false;
        String source = earlier.optString("source");
        if (!source.isEmpty()) {
            if (!source.equals(later.optString("source"))) return false;
            if (later.optBoolean("fallback")
                    && (!earlier.optBoolean("fallback")
                            || earlier.optString("host").isEmpty()
                                    && earlier.optString("pattern").isEmpty()
                                    && earlier.optString("ext").isEmpty()
                                    && earlier.optString("mime").isEmpty())) return false;
        }
        String host = earlier.optString("host"), other = later.optString("host");
        if (!host.isEmpty() && !Routing.hostCovers(host, other)) return false;
        String ext = earlier.optString("ext"), pattern = earlier.optString("pattern");
        if (!ext.isEmpty() && !ext.equalsIgnoreCase(later.optString("ext"))) return false;
        if (!pattern.isEmpty()
                && !pattern.equals("*")
                && !pattern.equals(later.optString("pattern"))) return false;
        String mime = earlier.optString("mime"), type = later.optString("mime");
        return mime.isEmpty()
                || mime.equalsIgnoreCase(type)
                || mime.endsWith("/*") && type.regionMatches(true, 0, mime, 0, mime.length() - 1);
    }

    List<JSONObject> matches(Routing item) {
        List<JSONObject> found = new ArrayList<>();
        for (JSONObject r : rules) {
            int scope = r.optInt("scope");
            if (scope != 0 && scope != item.scope) continue;
            if (item.matches(
                    r.optString("source"),
                    r.optBoolean("fallback"),
                    r.optString("host"),
                    r.optString("pattern"),
                    r.optString("ext"),
                    r.optString("mime"))) found.add(r);
        }
        return found;
    }

    JSONObject match(Routing item) {
        List<JSONObject> found = matches(item);
        return found.isEmpty() ? null : found.get(0);
    }

    private static boolean sameConditions(JSONObject earlier, JSONObject later) {
        return earlier.optInt("scope") == later.optInt("scope")
                && earlier.optBoolean("fallback") == later.optBoolean("fallback")
                && earlier.optString("source").equals(later.optString("source"))
                && earlier.optString("host").equalsIgnoreCase(later.optString("host"))
                && earlier.optString("pattern").equals(later.optString("pattern"))
                && earlier.optString("ext").equalsIgnoreCase(later.optString("ext"))
                && earlier.optString("mime").equalsIgnoreCase(later.optString("mime"));
    }

    private static boolean sameOutcome(JSONObject earlier, JSONObject later) {
        int action = earlier.optInt("action");
        if (action != later.optInt("action")) return false;
        if (action == 0) return true;
        Set<String> a = new TreeSet<>(Arrays.asList(earlier.optString("apps").split(",")));
        Set<String> b = new TreeSet<>(Arrays.asList(later.optString("apps").split(",")));
        return a.equals(b);
    }

    /** Explain why an earlier rule makes this rule redundant or conflicting. */
    static String ruleWarning(List<JSONObject> rules, int index) {
        JSONObject later = rules.get(index);
        for (int j = 0; j < index; j++) {
            JSONObject earlier = rules.get(j);
            if (sameConditions(earlier, later)) {
                boolean same = sameOutcome(earlier, later);
                return (same ? "Duplicate of rule " : "Conflicts with rule ")
                        + (j + 1)
                        + (same ? "" : " (first wins)");
            }
            if (covers(earlier, later)) return "Covered by rule " + (j + 1);
        }
        return "";
    }

    static boolean active(long now, long until) {
        return until > now && until <= now + MAX_TEMPORARY_MINUTES * 60000L;
    }

    void remember(String pkg, int minutes) {
        SharedPreferences.Editor edit = temporary.edit();
        int bounded = Math.max(0, Math.min(minutes, MAX_TEMPORARY_MINUTES));
        if (bounded == 0 || pkg.isEmpty()) {
            edit.remove(prefix).remove(prefix + "until").apply();
            return;
        }
        edit.putString(prefix, pkg)
                .putLong(prefix + "until", System.currentTimeMillis() + bounded * 60000L)
                .apply();
    }

    int temporaryRemainingMinutes() {
        long now = System.currentTimeMillis(), until = temporary.getLong(prefix + "until", 0);
        return active(now, until) ? (int) Math.max(1, (until - now + 59999) / 60000) : 0;
    }

    String temporaryTarget() {
        return active(System.currentTimeMillis(), temporary.getLong(prefix + "until", 0))
                ? temporary.getString(prefix, "")
                : "";
    }

    String effectiveTarget() {
        String pkg = temporaryTarget();
        return pkg.isEmpty() ? target() : pkg;
    }

    String website(Routing item) {
        return item.origin.isEmpty()
                ? ""
                : prefs.getString(item.group + "/site:" + item.origin, "");
    }

    String siteList(Routing item) {
        return item.origin.isEmpty()
                ? ""
                : prefs.getString(item.group + "/siteList:" + item.origin, "");
    }

    Map<String, String> named(String start) {
        Map<String, String> result = new TreeMap<>();
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet())
            if (e.getKey().startsWith(start))
                result.put(e.getKey().substring(start.length()), (String) e.getValue());
        return result;
    }

    static boolean validGroup(String name) {
        return validName(name) && name.equals(name.trim()) && !name.contains("/");
    }

    int mode(String pkg) {
        return prefs.getInt(prefix + "mode:" + pkg, 0);
    }

    String target() {
        return prefs.getString(prefix + "target", "");
    }

    static boolean auto(String target, List<String> visible) {
        return !target.isEmpty() && visible.contains(target);
    }

    int sort() {
        return prefs.getInt(prefix + "sort", 0);
    }

    boolean flag(String key) {
        return prefs.getBoolean(
                layoutKey(key), key.equals("grid") && prefs.getBoolean("grid", true));
    }

    void toggle(String key) {
        prefs.edit().putBoolean(layoutKey(key), !flag(key)).apply();
    }

    void restore(boolean all) {
        SharedPreferences.Editor edit = prefs.edit();
        for (String k : prefs.getAll().keySet()) {
            if (all ? k.contains("/hidden:") : k.startsWith(prefix + "hidden:")) edit.remove(k);
        }
        edit.apply();
    }

    List<String> recent(List<String> eligible) {
        List<String> result = new ArrayList<>();
        String key = prefix + "time:";
        for (String pkg : eligible) if (prefs.getLong(key + pkg, 0) > 0) result.add(pkg);
        Collections.sort(
                result,
                (a, b) ->
                        Long.valueOf(prefs.getLong(key + b, 0))
                                .compareTo(prefs.getLong(key + a, 0)));
        return result.subList(0, Math.min(5, result.size()));
    }

    long uses(String pkg) {
        return prefs.getLong(prefix + "count:" + pkg, 0);
    }

    void used(String pkg) {
        String count = prefix + "count:" + pkg;
        prefs.edit()
                .putLong(count, prefs.getLong(count, 0) + 1)
                .putLong(prefix + "time:" + pkg, System.currentTimeMillis())
                .apply();
    }

    long rank(String pkg) {
        switch (sort()) {
            case 1:
                return -prefs.getLong(prefix + "count:" + pkg, 0);
            case 2:
            case SMART:
                return -prefs.getLong(prefix + "time:" + pkg, 0);
            case 3:
                return order.contains(pkg) ? order.indexOf(pkg) : Integer.MAX_VALUE;
            default:
                return 0;
        }
    }

    int favoriteRank(String pkg) {
        int index = favoriteOrder.indexOf(pkg);
        return index < 0 ? Integer.MAX_VALUE : index;
    }

    void move(List<String> visible, int index, int delta) {
        String pkg = visible.get(index);
        String neighbor = visible.get(index + delta);
        if (flag("fav:" + pkg)) {
            for (String name : visible)
                if (flag("fav:" + name) && !favoriteOrder.contains(name)) favoriteOrder.add(name);
            favoriteOrder.remove(pkg);
            favoriteOrder.add(favoriteOrder.indexOf(neighbor) + (delta > 0 ? 1 : 0), pkg);
            prefs.edit()
                    .putString(prefix + "favoriteOrder", TextUtils.join(",", favoriteOrder))
                    .apply();
            return;
        }
        if (sort() != 3) order.clear();
        for (String name : visible) if (!order.contains(name)) order.add(name);
        order.remove(pkg);
        order.add(order.indexOf(neighbor) + (delta > 0 ? 1 : 0), pkg);
        prefs.edit()
                .putInt(prefix + "sort", 3)
                .putString(prefix + "order", TextUtils.join(",", order))
                .apply();
    }
}
