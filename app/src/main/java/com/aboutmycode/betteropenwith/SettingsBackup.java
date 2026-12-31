package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import android.os.Build;

import java.io.*;
import java.util.Map;

final class SettingsBackup {
    private static final int EXPORT = 31, IMPORT = 32;
    private final Surface activity;
    private final SharedPreferences prefs;

    SettingsBackup(Surface activity) {
        this.activity = activity;
        prefs = activity.getSharedPreferences("selector", 0);
    }

    void menu() {
        if (Build.VERSION.SDK_INT < 19) {
            activity.notice("The document picker requires Android 4.4 or later");
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle("Settings backup")
                .setMessage(
                        "Save an unencrypted JSON file locally. It includes saved websites, rules,"
                            + " shortcuts, groups, app names and usage counts. Only import files"
                            + " you trust.")
                .setPositiveButton("Export", (d, i) -> pick(EXPORT))
                .setNeutralButton("Import", (d, i) -> pick(IMPORT))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pick(int operation) {
        if (Build.VERSION.SDK_INT < 19) return;
        Intent intent =
                new Intent(
                                operation == EXPORT
                                        ? Intent.ACTION_CREATE_DOCUMENT
                                        : Intent.ACTION_OPEN_DOCUMENT)
                        .setType(operation == EXPORT ? "application/json" : "*/*")
                        .addCategory(Intent.CATEGORY_OPENABLE)
                        .putExtra(Intent.EXTRA_LOCAL_ONLY, true);
        if (operation == EXPORT) intent.putExtra(Intent.EXTRA_TITLE, "OpenWithStyle.json");
        try {
            activity.startActivityForResult(intent, operation);
        } catch (ActivityNotFoundException missing) {
            activity.notice("No document picker available");
        }
    }

    void handle(int operation, Uri uri) {
        if (uri == null
                || !"content".equals(uri.getScheme())
                || (operation != EXPORT && operation != IMPORT)) return;
        new Thread(
                        () -> {
                            try {
                                if (operation == EXPORT) {
                                    byte[] data = Backup.encode(prefs.getAll()).getBytes("UTF-8");
                                    if (data.length > Backup.LIMIT) throw new IOException();
                                    try (OutputStream stream =
                                            activity.getContentResolver()
                                                    .openOutputStream(uri, "wt")) {
                                        stream.write(data);
                                    }
                                    activity.runOnUiThread(
                                            () -> activity.notice("Settings exported"));
                                } else {
                                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                                    try (InputStream stream =
                                            activity.getContentResolver().openInputStream(uri)) {
                                        byte[] buffer = new byte[8192];
                                        int n;
                                        while ((n = stream.read(buffer)) != -1) {
                                            if (bytes.size() + n > Backup.LIMIT)
                                                throw new IOException();
                                            bytes.write(buffer, 0, n);
                                        }
                                    }
                                    Map<String, Object> settings =
                                            Backup.decode(bytes.toString("UTF-8"));
                                    activity.runOnUiThread(() -> confirm(settings));
                                }
                            } catch (Exception badFile) {
                                activity.runOnUiThread(
                                        () ->
                                                activity.notice(
                                                        operation == EXPORT
                                                                ? "Export failed"
                                                                : "Cannot read this backup."
                                                                        + " Settings unchanged."));
                            }
                        })
                .start();
    }

    private void confirm(Map<String, Object> settings) {
        if (activity.isFinishing()
                || activity.isChangingConfigurations()
                || Build.VERSION.SDK_INT >= 17 && activity.isDestroyed()) return;
        new AlertDialog.Builder(activity)
                .setTitle("Replace current settings?")
                .setMessage(
                        "This backup contains "
                                + Backup.describe(settings)
                                + ".\n\nThis replaces all rules and preferences. Imported website"
                                + " preferences and rules may automatically open links in other"
                                + " apps.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Replace",
                        (d, i) -> {
                            SharedPreferences.Editor edit = prefs.edit().clear();
                            activity.getSharedPreferences("temporary", 0).edit().clear().apply();
                            for (Map.Entry<String, Object> e : settings.entrySet()) {
                                Object v = e.getValue();
                                String k = e.getKey();
                                if (v instanceof Long) edit.putLong(k, (Long) v);
                                else if (v instanceof Integer) edit.putInt(k, (Integer) v);
                                else if (v instanceof Boolean) edit.putBoolean(k, (Boolean) v);
                                else edit.putString(k, (String) v);
                            }
                            edit.apply();
                            activity.recreate();
                        })
                .show();
    }
}
