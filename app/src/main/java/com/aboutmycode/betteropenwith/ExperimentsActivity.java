package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.widget.*;

import java.util.*;

public final class ExperimentsActivity extends Surface {
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle saved) {
        theme(false);
        super.onCreate(saved);
        prefs = getSharedPreferences("experiments", MODE_PRIVATE);
        home();
    }

    static Map<String, String> shortcuts(Context context) {
        Map<String, String> result = new TreeMap<>();
        for (Map.Entry<String, ?> entry :
                context.getSharedPreferences("experiments", MODE_PRIVATE).getAll().entrySet()) {
            if (entry.getKey().startsWith("shortcut:"))
                result.put(entry.getKey().substring(9), (String) entry.getValue());
        }
        return result;
    }

    private void home() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(paper);
        LinearLayout body = box(false, 20);
        centerContent(body, AdaptiveLayout.settingsWidthDp(windowWidthDp()));
        scroll.addView(body);
        setContentView(scroll);
        body.addView(text("HarmonyOS integration", 24, ink, true));
        body.addView(
                text(
                        "Enable Open in HarmonyOS where available. Huawei chooses the receiving"
                            + " app. Use Selector actions to choose a button or grid icon by type.",
                        15,
                        muted,
                        false));
        CheckBox enable = new CheckBox(this);
        enable.setText(R.string.enable_system_tools);
        enable.setTextColor(ink);
        enable.setMinHeight(dp(54));
        enable.setChecked(prefs.getBoolean("enabled", false));
        spaced(body, enable);
        LinearLayout demo = box(false, 0);
        LinearLayout first = box(true, 0);
        grow(first, button("Selector actions", v -> configureActions()));
        first.addView(new Space(this), dp(6), 1);
        grow(
                first,
                button(
                        "Try a public link",
                        v -> SystemTools.demo(this, "https://example.com/", null)));
        demo.addView(first);
        spaced(demo, button("Button order", v -> orderButtons()));
        LinearLayout samples = box(true, 0);
        grow(
                samples,
                button(
                        "Try a public video",
                        v ->
                                SystemTools.demo(
                                        this,
                                        "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
                                        "video/mp4")));
        samples.addView(new Space(this), dp(6), 1);
        grow(
                samples,
                button(
                        "Try a public PDF",
                        v ->
                                SystemTools.demo(
                                        this,
                                        "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf",
                                        "application/pdf")));
        spaced(demo, samples);
        LinearLayout local = box(true, 0);
        grow(local, button("Huawei entries", v -> HuaweiEntry.settings(this)));
        local.addView(new Space(this), dp(6), 1);
        grow(local, button("Local samples", v -> SampleProvider.show(this)));
        spaced(demo, local);
        StreamBridge.addDiagnostics(this, demo);
        demo.setVisibility(enable.isChecked() ? android.view.View.VISIBLE : android.view.View.GONE);
        enable.setOnCheckedChangeListener(
                (b, on) -> {
                    prefs.edit().putBoolean("enabled", on).apply();
                    demo.setVisibility(on ? android.view.View.VISIBLE : android.view.View.GONE);
                });
        spaced(body, demo);
        spaced(
                body,
                button(
                        "Advanced",
                        v ->
                                new AlertDialog.Builder(this)
                                        .setTitle("Diagnostics")
                                        .setItems(
                                                new String[] {
                                                    "Compatibility diagnostics",
                                                    "Handler checks",
                                                    "Exported activities"
                                                },
                                                (d, i) -> {
                                                    if (i == 0) diagnostics(this, null);
                                                    else if (i == 1) HuaweiChecks.show(this);
                                                    else HuaweiEntry.report(this);
                                                })
                                        .setNegativeButton("Cancel", null)
                                        .show()));
        body.addView(
                text(
                        "System tools can bypass app filters. Sharing or copying includes private"
                                + " parameters.",
                        14,
                        muted,
                        false));
        spaced(body, text("App shortcuts", 19, ink, true));
        body.addView(
                text(
                        "Use the destination app's documented link format. Shortcuts and this"
                                + " switch stay on this device and are excluded from backups.",
                        14,
                        muted,
                        false));
        for (Map.Entry<String, String> entry : shortcuts(this).entrySet())
            spaced(body, button(entry.getKey(), v -> edit(entry.getKey(), entry.getValue())));
        spaced(body, button("Add shortcut", v -> edit("", "")));
        spaced(body, button("Done", v -> finish()));
    }

    private void orderButtons() {
        java.util.List<Integer> order = SystemTools.buttonOrder(prefs);
        String[] names = new String[order.size()];
        for (int i = 0; i < names.length; i++) names[i] = SystemTools.ACTIONS[order.get(i)];
        new AlertDialog.Builder(this)
                .setTitle("Move a button to the front")
                .setItems(
                        names,
                        (d, i) -> {
                            order.add(0, order.remove(i));
                            prefs.edit()
                                    .putString(
                                            "buttonOrder", android.text.TextUtils.join("", order))
                                    .apply();
                            orderButtons();
                        })
                .setNeutralButton("Reset", (d, i) -> prefs.edit().remove("buttonOrder").apply())
                .setPositiveButton("Done", null)
                .show();
    }

    private void configureActions() {
        boolean[] checked = new boolean[SystemTools.ACTIONS.length];
        for (int i = 0; i < checked.length; i++) checked[i] = prefs.getBoolean("action:" + i, true);
        new AlertDialog.Builder(this)
                .setTitle("Show in selector")
                .setMultiChoiceItems(
                        SystemTools.ACTIONS,
                        checked,
                        (d, i, on) -> prefs.edit().putBoolean("action:" + i, on).apply())
                .setNeutralButton("By type", (d, i) -> HarmonyAction.types(this))
                .setPositiveButton("Done", null)
                .show();
    }

    private EditText field(String hint, String value, int max) {
        EditText field = new EditText(this);
        field.setSingleLine();
        field.setHint(hint);
        field.setText(value);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(max)});
        return field;
    }

    private void edit(String old, String template) {
        LinearLayout form = box(false, 16);
        EditText name = field("Shortcut name", old, 48),
                prefix = field("Link prefix", template, 512);
        form.addView(name);
        form.addView(prefix);
        form.addView(
                text(
                        "Example: player://open?url={url}\n"
                            + "The encoded original link replaces {url}. If omitted it is appended."
                            + " Never save tokens here.",
                        14,
                        muted,
                        false));
        AlertDialog.Builder builder =
                new AlertDialog.Builder(this)
                        .setTitle("App shortcut")
                        .setView(form)
                        .setPositiveButton("Save", null)
                        .setNegativeButton("Cancel", null);
        if (!old.isEmpty())
            builder.setNeutralButton(
                    "Delete",
                    (d, i) -> {
                        prefs.edit().remove("shortcut:" + old).apply();
                        home();
                    });
        AlertDialog dialog = builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(
                        v -> {
                            String label = name.getText().toString().trim(),
                                    link = prefix.getText().toString().trim();
                            if (label.isEmpty()
                                    || (!old.equals(label)
                                            && prefs.contains("shortcut:" + label))) {
                                name.setError("Use a unique name");
                                return;
                            }
                            if (!link.contains(Shortcut.TOKEN)) link += Shortcut.TOKEN;
                            if (!Shortcut.valid(link)) {
                                prefix.setError("Use a custom scheme with /{url} or ={url}");
                                return;
                            }
                            prefs.edit()
                                    .remove("shortcut:" + old)
                                    .putString("shortcut:" + label, link)
                                    .apply();
                            dialog.dismiss();
                            home();
                        });
    }

    static void diagnostics(Surface activity, Set<String> current) {
        PackageManager pm = activity.getPackageManager();
        StringBuilder report =
                new StringBuilder("Android API ")
                        .append(Build.VERSION.SDK_INT)
                        .append(" · ")
                        .append(Build.MANUFACTURER)
                        .append(" ")
                        .append(Build.MODEL);
        report.append(
                "\n"
                    + "Android-visible handlers only. Package names cannot confirm native support"
                    + " or the hosting container. No links are opened.\n");
        if (current != null) section(report, pm, "Current request before filters", current);
        Uri sample = Uri.parse("http://example.invalid/sample.mp4");
        probe(report, activity, "HTTP link", new Intent(Intent.ACTION_VIEW, sample));
        probe(
                report,
                activity,
                "MP4 video",
                new Intent(Intent.ACTION_VIEW).setDataAndType(sample, "video/mp4"));
        probe(
                report,
                activity,
                "HTTPS link",
                new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.invalid/")));
        probe(report, activity, "Share text", new Intent(Intent.ACTION_SEND).setType("text/plain"));
        probe(
                report,
                activity,
                "PDF file",
                new Intent(Intent.ACTION_VIEW).setType("application/pdf"));
        showReport(activity, "Compatibility diagnostics", report);
    }

    static void advanced(Surface activity) {
        StringBuilder report =
                new StringBuilder(
                        "Synthetic Android requests only. No links opened. Results do not establish"
                                + " native support.\n");
        Uri clip = Uri.parse("https://example.invalid/sample.mp4");
        probe(report, activity, "HTTPS MP4 without type", new Intent(Intent.ACTION_VIEW, clip));
        probe(
                report,
                activity,
                "HTTPS MP4 with type",
                new Intent(Intent.ACTION_VIEW).setDataAndType(clip, "video/mp4"));
        probe(
                report,
                activity,
                "RTSP",
                new Intent(Intent.ACTION_VIEW, Uri.parse("rtsp://example.invalid/live")));
        probe(
                report,
                activity,
                "HTTPS PDF",
                new Intent(Intent.ACTION_VIEW)
                        .setDataAndType(
                                Uri.parse("https://example.invalid/sample.pdf"),
                                "application/pdf"));
        for (String type :
                new String[] {"application/pdf", "video/mp4", "image/jpeg", "audio/mpeg"}) {
            probe(
                    report,
                    activity,
                    "Content · " + type,
                    new Intent(Intent.ACTION_VIEW)
                            .setDataAndType(Uri.parse("content://example.invalid/sample"), type));
        }
        showReport(activity, "Advanced diagnostics", report);
    }

    static void showReport(Surface activity, String title, StringBuilder report) {
        ScrollView scroll = new ScrollView(activity);
        TextView view = activity.text(report.toString(), 14, activity.ink, false);
        view.setTextIsSelectable(true);
        scroll.addView(view);
        scroll.setPadding(activity.dp(12), 0, activity.dp(12), 0);
        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(scroll)
                .setPositiveButton("Close", null)
                .show();
    }

    private static void probe(StringBuilder report, Surface activity, String title, Intent query) {
        Map<String, Set<String>> components = new TreeMap<>();
        for (ResolveInfo info :
                activity.getPackageManager()
                        .queryIntentActivities(query, PackageManager.MATCH_DEFAULT_ONLY)) {
            ActivityInfo ai = info.activityInfo;
            if (ai.exported && ai.enabled && !Resolver.excluded(activity, ai.packageName)) {
                if (!components.containsKey(ai.packageName))
                    components.put(ai.packageName, new TreeSet<>());
                components.get(ai.packageName).add(ai.name);
            }
        }
        section(report, activity.getPackageManager(), title, components.keySet(), components);
    }

    private static void section(
            StringBuilder report, PackageManager pm, String title, Set<String> packages) {
        section(report, pm, title, packages, Collections.emptyMap());
    }

    private static void section(
            StringBuilder report,
            PackageManager pm,
            String title,
            Set<String> packages,
            Map<String, Set<String>> components) {
        report.append("\n").append(title).append(" · ").append(packages.size()).append("\n");
        for (String pkg : packages) {
            try {
                report.append(pm.getApplicationInfo(pkg, 0).loadLabel(pm)).append(" · ");
            } catch (PackageManager.NameNotFoundException ignored) {
            }
            report.append(pkg).append("\n");
            if (components.containsKey(pkg))
                for (String name : components.get(pkg))
                    report.append("  Activity: ").append(name).append("\n");
        }
    }
}
