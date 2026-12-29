package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.view.View;
import android.widget.*;

/** Consent is for a manual selector tap on one file type and installed activity. */
final class DirectHandoff {
    private final Surface owner;
    private final Intent request;
    private final String name, label, title;
    private final boolean file;
    private final Choices choices;

    DirectHandoff(
            Surface owner,
            Intent request,
            String name,
            String label,
            boolean file,
            Choices choices) {
        this.owner = owner;
        this.request = request;
        this.name = name;
        this.label = label;
        this.file = file;
        this.choices = choices;
        HuaweiEntry entry = HuaweiEntry.find(label);
        title = entry == null ? label : entry.title;
    }

    static void reset(Surface owner) {
        owner.getSharedPreferences("fileConsent", 0).edit().clear().apply();
        owner.notice("Trusted destinations cleared");
    }

    private String identity() {
        if (android.os.Build.VERSION.SDK_INT < 28) return null;
        try {
            PackageInfo info =
                    owner.getPackageManager()
                            .getPackageInfo(
                                    request.getPackage(), PackageManager.GET_SIGNING_CERTIFICATES);
            if (info.signingInfo == null || info.firstInstallTime <= 0 || info.lastUpdateTime <= 0)
                return null;
            Signature[] signers = info.signingInfo.getApkContentsSigners();
            if (signers == null || signers.length != 1) return null;
            return signers[0].toCharsString()
                    + ":"
                    + info.firstInstallTime
                    + ":"
                    + info.lastUpdateTime;
        } catch (PackageManager.NameNotFoundException | RuntimeException unavailable) {
            return null;
        }
    }

    void show() {
        show(true);
    }

    void show(boolean manual) {
        boolean wrapped =
                HuaweiChecks.CHOOSER.equals(name)
                        && Intent.ACTION_CHOOSER.equals(request.getAction());
        Intent payload = wrapped ? request.getParcelableExtra(Intent.EXTRA_INTENT) : request;
        String type = payload.getType();
        boolean eligible =
                manual
                        && choices != null
                        && file
                        && Intent.ACTION_VIEW.equals(payload.getAction())
                        && type != null
                        && type.matches("[a-z0-9.+_-]{1,48}/[a-z0-9.+_-]{1,100}");
        String id = eligible ? identity() : null;
        String key = request.getPackage() + "/" + name + ":" + type;
        SharedPreferences trusted = owner.getSharedPreferences("fileConsent", 0);
        if (id != null && id.equals(trusted.getString(key, null))) {
            if (!launch()) trusted.edit().remove(key).apply();
            return;
        }
        LinearLayout content = owner.box(false, 16);
        String message =
                file
                        ? "Allow read-only access to this file?"
                        : "Send the full link, including any access tokens?";
        if (choices == null) message += " This bypasses app filters.";
        if (!file && HuaweiEntry.PREVIEW.activity.equals(name))
            message += " Preview accepts this request, but playback is unverified.";
        if (wrapped) message += " Huawei chooses the receiving app and may open it immediately.";
        if (HuaweiEntry.MUSIC.activity.equals(name)
                || HuaweiEntry.DOCS.activity.equals(name)
                || (HuaweiChecks.CHOOSER.equals(name) && choices == null)
                || HuaweiChecks.SHARE.equals(name)) message += " Experimental destination.";
        content.addView(owner.text(message, 16, owner.ink, false));
        CheckBox remember = new CheckBox(owner);
        if (id != null) {
            remember.setText(owner.getString(R.string.remember_file, type, title));
            content.addView(remember);
        }
        TextView details =
                owner.text(
                        request.getPackage()
                                + "\n"
                                + name
                                + "\nPublisher and native support unverified.",
                        14,
                        owner.muted,
                        false);
        details.setVisibility(View.GONE);
        TextView toggle =
                owner.button(
                        "Show details",
                        v -> {
                            boolean expand = details.getVisibility() != View.VISIBLE;
                            details.setVisibility(expand ? View.VISIBLE : View.GONE);
                            ((TextView) v).setText(expand ? "Hide details" : "Show details");
                        });
        owner.spaced(content, toggle);
        content.addView(details);
        ScrollView scroll = new ScrollView(owner);
        scroll.addView(content);
        new AlertDialog.Builder(owner)
                .setTitle(title)
                .setView(scroll)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Continue",
                        (d, i) -> {
                            if (id != null && !id.equals(identity())) {
                                owner.notice("Destination changed. Choose again.");
                                return;
                            }
                            if (launch() && id != null && remember.isChecked())
                                trusted.edit().putString(key, id).apply();
                        })
                .show();
    }

    private boolean launch() {
        boolean started = false;
        if (HuaweiChecks.matches(owner, request, name)) {
            try {
                owner.startActivity(
                        new Intent(request)
                                .setClassName(request.getPackage(), name)
                                .putExtra(Resolver.MARKER, true));
                started = true;
            } catch (RuntimeException unavailable) {
                // No fallback: confirmation covers this activity only.
            }
        }
        owner.getSharedPreferences("experiments", 0)
                .edit()
                .putString(
                        "directResult",
                        title + (started ? " · launch accepted" : " · launch failed"))
                .apply();
        if (!started) owner.notice("Handler unavailable. Try the system picker.");
        else if (choices != null && !HuaweiChecks.CHOOSER.equals(name)) choices.used(label);
        return started;
    }
}
