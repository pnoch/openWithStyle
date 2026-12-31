package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;

import java.util.*;

/** The selector provides only eligible Android recipients and owns every launch. */
final class QuickAccess {
    private final Surface owner;
    private final Choices choices;
    private final Routing item;
    private final Map<String, String> apps;
    private final Surface.Selection select;
    private final Runnable stop, refresh;
    private final boolean web;

    QuickAccess(
            Surface owner,
            Choices choices,
            Routing item,
            boolean web,
            Map<String, String> apps,
            Surface.Selection select,
            Runnable stop,
            Runnable refresh) {
        this.owner = owner;
        this.choices = choices;
        this.item = item;
        this.web = web;
        this.apps = apps;
        this.select = select;
        this.stop = stop;
        this.refresh = refresh;
    }

    private void add(LinearLayout row, String title, Runnable run) {
        if (row.getChildCount() > 0) row.addView(new Space(owner), owner.dp(6), 1);
        TextView button =
                owner.button(
                        title,
                        v -> {
                            stop.run();
                            run.run();
                        });
        button.setSingleLine();
        button.setMaxWidth(owner.dp(260));
        button.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(button);
    }

    private void shortcut(LinearLayout row, String key, String title) {
        String pkg = choices.prefs.getString(key, "");
        if (apps.containsKey(pkg))
            add(
                    row,
                    title + " · " + apps.get(pkg),
                    () -> select.accept(Collections.singleton(pkg)));
    }

    View bar() {
        LinearLayout row = owner.box(true, 0);
        if (web) {
            shortcut(row, Choices.DOWNLOAD, "Download");
            shortcut(row, Choices.BROWSER, "Browse");
        }
        for (Map.Entry<String, String> group : choices.named("group:").entrySet()) {
            Set<String> members = new HashSet<>(Arrays.asList(group.getValue().split(",")));
            List<String> matches = new ArrayList<>();
            for (String pkg : apps.keySet()) if (members.contains(pkg)) matches.add(pkg);
            if (!matches.isEmpty())
                add(
                        row,
                        group.getKey(),
                        () ->
                                owner.picker(
                                        group.getKey(),
                                        matches,
                                        Collections.emptySet(),
                                        false,
                                        "Open",
                                        select));
        }
        if (row.getChildCount() == 0) return null;
        // Stop a countdown on first contact, even when a child button takes the gesture.
        HorizontalScrollView strip =
                new HorizontalScrollView(owner) {
                    @Override
                    public boolean dispatchTouchEvent(MotionEvent event) {
                        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) stop.run();
                        return super.dispatchTouchEvent(event);
                    }
                };
        strip.setContentDescription("Quick access");
        strip.addView(row);
        return strip;
    }

    void configure(String pkg) {
        Map<String, Runnable> actions = new LinkedHashMap<>();
        if (web) {
            if (!item.origin.isEmpty()) {
                boolean active = pkg.equals(choices.website(item));
                actions.put(
                        active ? "Remove website preference" : "Use for this website",
                        () -> website(pkg, active));
                actions.put("Choose apps for this website", this::websiteApps);
            }
            role(actions, pkg, Choices.DOWNLOAD, "Download shortcut");
            role(actions, pkg, Choices.BROWSER, "Browser shortcut");
        }
        actions.put("App groups", () -> groups(pkg));
        String[] names = actions.keySet().toArray(new String[0]);
        new AlertDialog.Builder(owner)
                .setTitle(apps.get(pkg) + "\n" + pkg)
                .setItems(names, (d, i) -> actions.get(names[i]).run())
                .show();
    }

    void show() {
        new AlertDialog.Builder(owner)
                .setTitle("Quick access")
                .setView(bar())
                .setNegativeButton("Close", null)
                .show();
    }

    private void role(Map<String, Runnable> actions, String pkg, String key, String title) {
        boolean remove = pkg.equals(choices.prefs.getString(key, ""));
        actions.put(
                remove ? "Remove " + title.toLowerCase(Locale.US) : title,
                () -> {
                    choices.prefs.edit().putString(key, remove ? null : pkg).apply();
                    refresh.run();
                });
    }

    private void website(String pkg, boolean remove) {
        String message = item.origin + "\n" + item.group + " · " + apps.get(pkg) + "\n" + pkg;
        if (!remove)
            message +=
                    "\n\n"
                            + "Automatically open this type from this website. This replaces its"
                            + " previous choice. Routing rules take priority.";
        new AlertDialog.Builder(owner)
                .setTitle(remove ? "Remove website preference?" : "Use for this website?")
                .setMessage(message)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        remove ? "Remove" : "Save",
                        (d, i) -> {
                            SharedPreferences.Editor edit =
                                    choices.prefs
                                            .edit()
                                            .putString(
                                                    choices.prefix + "site:" + item.origin,
                                                    remove ? null : pkg);
                            if (!remove) edit.remove(choices.prefix + "siteList:" + item.origin);
                            edit.apply();
                            refresh.run();
                        })
                .show();
    }

    private void websiteApps() {
        String current = choices.siteList(item);
        List<String> selected = new ArrayList<>();
        for (String pkg : current.split(",")) if (apps.containsKey(pkg)) selected.add(pkg);
        owner.picker(
                "Apps for this website · " + item.group,
                new ArrayList<>(apps.keySet()),
                selected,
                true,
                "Apply",
                picked -> {
                    String value = TextUtils.join(",", picked);
                    SharedPreferences.Editor edit = choices.prefs.edit();
                    edit.putString(
                            choices.prefix + "siteList:" + item.origin,
                            value.isEmpty() ? null : value);
                    if (!value.isEmpty()) edit.remove(choices.prefix + "site:" + item.origin);
                    edit.apply();
                    refresh.run();
                });
    }

    private void groups(String pkg) {
        Map<String, String> saved = choices.named("group:");
        Set<String> names =
                new LinkedHashSet<>(Arrays.asList("Players", "Browsers", "Downloaders"));
        names.addAll(saved.keySet());
        ScrollView scroll = new ScrollView(owner);
        LinearLayout body = owner.box(false, 12);
        scroll.addView(body);
        List<CheckBox> boxes = new ArrayList<>();
        for (String name : names) {
            CheckBox box = new CheckBox(owner);
            box.setText(name);
            box.setMinHeight(owner.dp(48));
            box.setChecked(
                    saved.containsKey(name)
                            && Arrays.asList(saved.get(name).split(",")).contains(pkg));
            boxes.add(box);
            body.addView(box);
        }
        EditText custom = new EditText(owner);
        custom.setHint("New group name");
        custom.setSingleLine();
        custom.setFilters(new InputFilter[] {new InputFilter.LengthFilter(40)});
        body.addView(custom);
        new AlertDialog.Builder(owner)
                .setTitle("App groups · " + apps.get(pkg))
                .setView(scroll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Save",
                        (d, i) -> {
                            String extra = custom.getText().toString().trim();
                            if (!extra.isEmpty() && !Choices.validGroup(extra)) {
                                owner.notice("Choose a name without slashes or control characters");
                                return;
                            }
                            SharedPreferences.Editor edit = choices.prefs.edit();
                            for (CheckBox box : boxes) {
                                String name = box.getText().toString();
                                Set<String> members = new LinkedHashSet<>();
                                if (saved.containsKey(name))
                                    members.addAll(Arrays.asList(saved.get(name).split(",")));
                                if (box.isChecked() || name.equals(extra)) members.add(pkg);
                                else members.remove(pkg);
                                edit.putString(
                                        "group:" + name,
                                        members.isEmpty() ? null : TextUtils.join(",", members));
                            }
                            if (!extra.isEmpty() && !names.contains(extra))
                                edit.putString("group:" + extra, pkg);
                            edit.apply();
                            refresh.run();
                        })
                .show();
    }
}
