package com.aboutmycode.betteropenwith;

import org.json.*;

import java.util.*;

/** Parse the complete document before opening a preferences editor. */
final class Backup {
    static final int LIMIT = 1024 * 1024;

    static String encode(Map<String, ?> values) throws JSONException {
        JSONObject settings = new JSONObject(values);
        if (settings.has("rules"))
            settings.put("rules", new JSONArray(settings.getString("rules")));
        return new JSONObject().put("version", 1).put("settings", settings).toString();
    }

    static String describe(Map<String, ?> settings) {
        int rules = 0, sites = 0, renamed = 0, groups = 0, shortcuts = 0;
        Object raw = settings.get("rules");
        if (raw instanceof String) {
            try {
                rules = new JSONArray((String) raw).length();
            } catch (JSONException invalid) {
                rules = 0;
            }
        }
        for (String key : settings.keySet()) {
            if (key.startsWith("group:")) groups++;
            else if (key.startsWith("shortcut:")) shortcuts++;
            else {
                int slash = key.indexOf('/');
                if (slash <= 0 || !Arrays.asList(Routing.TYPES).contains(key.substring(0, slash)))
                    continue;
                String field = key.substring(slash + 1);
                if (field.startsWith("site:") || field.startsWith("siteList:")) sites++;
                else if (field.startsWith("name:")) renamed++;
            }
        }
        return plural(rules, "rule")
                + ", "
                + plural(sites, "website preference")
                + ", "
                + plural(renamed, "renamed app")
                + ", "
                + plural(groups, "group")
                + ", "
                + plural(shortcuts, "shortcut");
    }

    private static String plural(int count, String label) {
        return count + " " + label + (count == 1 ? "" : "s");
    }

    static Map<String, Object> decode(String json) throws JSONException {
        JSONObject doc = new JSONObject(json);
        require(Integer.valueOf(1).equals(doc.get("version")));
        JSONObject settings = doc.getJSONObject("settings");
        Map<String, Object> result = new HashMap<>();
        Iterator<String> keys = settings.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            Object value = settings.get(key);
            if (key.equals("rules")) {
                JSONArray rules = settings.getJSONArray(key);
                for (int i = 0; i < rules.length(); i++) validateRule(rules.getJSONObject(i));
                value = rules.toString();
            } else if (key.equals(Choices.BROWSER) || key.equals(Choices.DOWNLOAD)) {
                require(value instanceof String);
                packages((String) value, true);
            } else if (key.startsWith("group:")) {
                require(Choices.validGroup(key.substring(6)) && value instanceof String);
                packages((String) value, false);
            } else if (key.equals("theme")) range(value, Choices.THEMES.length - 1);
            else if (key.equals("accent"))
                require(value instanceof String && ((String) value).matches("[0-9a-fA-F]{6}"));
            else if (key.equals("grid") || key.equals("preview")) require(value instanceof Boolean);
            else {
                int slash = key.indexOf('/');
                require(
                        slash > 0
                                && Arrays.asList(Routing.TYPES).contains(key.substring(0, slash)));
                String field = key.substring(slash + 1);
                if (field.startsWith("wide:")) {
                    field = field.substring(5);
                    require(Choices.layoutField(field));
                }
                if (field.matches(
                                "separateWide|grid|compact|favoritesRow|recentRow|expandable|iconFavorites|clearTiles|slim|iconGrid")
                        || key.equals("Links/focusWeb")
                        || field.matches("(fav|hidden):[a-zA-Z0-9_.]+"))
                    require(value instanceof Boolean);
                else if (field.startsWith("siteList:")) {
                    String origin = field.substring(9);
                    require(
                            value instanceof String
                                    && !origin.isEmpty()
                                    && origin.length() <= 512
                                    && origin.equals(
                                            new Routing(origin, null, null, null, 7).origin));
                    packages((String) value, false);
                    require(
                            !Arrays.asList(((String) value).split(","))
                                    .contains(HarmonyAction.TARGET));
                } else if (field.startsWith("site:")) {
                    String origin = field.substring(5);
                    require(
                            value instanceof String
                                    && !origin.isEmpty()
                                    && origin.length() <= 512
                                    && origin.equals(
                                            new Routing(origin, null, null, null, 7).origin));
                    packages((String) value, true);
                    require(!HarmonyAction.TARGET.equals(value));
                } else if (field.matches("(count|time):[a-zA-Z0-9_.]+")) {
                    require(
                            (value instanceof Integer || value instanceof Long)
                                    && ((Number) value).longValue() >= 0);
                    value = ((Number) value).longValue();
                } else if (field.equals("order")
                        || field.equals("favoriteOrder")
                        || field.equals("target")) {
                    require(value instanceof String);
                    packages((String) value, field.equals("target"));
                } else if (field.equals("sort")) range(value, Choices.SORT.length - 1);
                else if (field.matches("mode:[a-zA-Z0-9_.]+"))
                    range(value, Resolver.MODES.length - 1);
                else if (field.equals("delay")) range(value, 30);
                else if (field.equals("columns")) range(value, 9);
                else if (field.equals("width")) range(value, Choices.WIDTHS.length - 1);
                else if (field.equals("radius")) range(value, Choices.RADII.length - 1);
                else if (field.equals("dimming")) range(value, Choices.DIMMING.length - 1);
                else if (field.equals("labelLines")) range(value, Choices.LINES.length - 1);
                else if (field.matches(
                        "position|height|size|preview|spacing|tileHeight|labelSize|opacity"))
                    range(value, 2);
                else if (field.matches("name:[a-zA-Z0-9_.]+"))
                    require(value instanceof String && Choices.validName((String) value));
                else throw new JSONException("Unknown preference");
            }
            result.put(key, value);
        }
        require(!result.isEmpty());
        return result;
    }

    private static void packages(String value, boolean single) throws JSONException {
        require(!single || !value.contains(","));
        for (String pkg : value.split(",", -1)) require(pkg.matches("[a-zA-Z0-9_.]+"));
    }

    static JSONObject parseRule(String text) throws JSONException {
        require(text != null && text.length() <= 65536);
        JSONObject rule = new JSONObject(text);
        validateRule(rule);
        return rule;
    }

    private static void validateRule(JSONObject r) throws JSONException {
        List<String> known =
                Arrays.asList(
                        "name",
                        "source",
                        "scope",
                        "fallback",
                        "host",
                        "pattern",
                        "ext",
                        "mime",
                        "action",
                        "apps");
        java.util.Iterator<String> keys = r.keys();
        while (keys.hasNext()) require(known.contains(keys.next()));
        range(r.get("action"), 2);
        require(r.get("fallback") instanceof Boolean);
        if (r.has("scope")) range(r.get("scope"), Routing.SCOPES.length - 1);
        boolean condition = r.optInt("scope") != 0;
        for (String field :
                new String[] {"source", "host", "pattern", "ext", "mime", "name", "apps"}) {
            require(r.get(field) instanceof String);
            String text = r.getString(field);
            require(text.length() <= (field.equals("apps") ? 16384 : 512));
            if (field.equals("host")) require(Routing.validHostRule(text));
            if (!field.equals("name") && !field.equals("apps") && !text.trim().isEmpty())
                condition = true;
        }
        require(condition);
        if (r.getInt("action") != 0) packages(r.getString("apps"), r.getInt("action") == 1);
    }

    private static void range(Object n, int max) throws JSONException {
        require(n instanceof Integer && (Integer) n >= 0 && (Integer) n <= max);
    }

    private static void require(boolean valid) throws JSONException {
        if (!valid) throw new JSONException("Invalid backup");
    }
}
