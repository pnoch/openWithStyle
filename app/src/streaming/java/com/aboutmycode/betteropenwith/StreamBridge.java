package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.*;
import android.net.Uri;
import android.os.*;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.UUID;

final class StreamBridge {
    static Runnable action(FileHandlerActivity owner, Uri uri, String mime) {
        if (Build.VERSION.SDK_INT < 26) return null;
        VideoSource source;
        try {
            source = new VideoSource(uri.toString(), mime);
        } catch (IOException | URISyntaxException | RuntimeException invalid) {
            return null;
        }
        Uri local =
                new Uri.Builder()
                        .scheme("content")
                        .authority(BuildConfig.APPLICATION_ID + ".stream")
                        .appendPath(UUID.randomUUID().toString())
                        .appendPath(source.filename)
                        .build();
        Intent request =
                new Intent(Intent.ACTION_VIEW)
                        .setDataAndType(local, mime)
                        .setPackage(HuaweiEntry.FRAMEWORK)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        request.setClipData(ClipData.newRawUri("Video", local));
        if (!HuaweiChecks.matches(owner, request, HuaweiEntry.PREVIEW.activity)) return null;
        String warning =
                "http".equals(uri.getScheme())
                        ? "\n"
                              + "HTTP is unencrypted. Anyone on the network may read or change the"
                              + " video and link."
                        : "";
        return () ->
                new AlertDialog.Builder(owner)
                        .setTitle("Stream to Huawei Preview?")
                        .setMessage(
                                "Connect to "
                                        + source.origin()
                                        + " using the full link, including tokens?"
                                        + warning
                                        + "\n\n"
                                        + "Preview gets temporary read access to the video. This"
                                        + " uses data and replaces any previous stream. Playback is"
                                        + " experimental.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Stream", (d, i) -> prepare(owner, source, request))
                        .show();
    }

    private static void prepare(FileHandlerActivity owner, VideoSource source, Intent request) {
        ProgressDialog progress = new ProgressDialog(owner);
        progress.setMessage("Checking video range support…");
        AsyncTask<Void, Void, Boolean> task =
                new AsyncTask<Void, Void, Boolean>() {
                    protected Boolean doInBackground(Void... unused) {
                        try {
                            source.probe();
                            return true;
                        } catch (IOException | RuntimeException unavailable) {
                            return false;
                        }
                    }

                    protected void onPostExecute(Boolean ready) {
                        if (owner.isFinishing()
                                || owner.pendingStream != progress
                                || !progress.isShowing()) return;
                        owner.pendingStream = null;
                        progress.dismiss();
                        String preview = HuaweiEntry.PREVIEW.activity;
                        if (ready && HuaweiChecks.matches(owner, request, preview)) {
                            StreamProvider.publish(owner, request.getData(), source);
                            try {
                                owner.startActivity(
                                        new Intent(request)
                                                .setClassName(HuaweiEntry.FRAMEWORK, preview)
                                                .putExtra(Resolver.MARKER, true));
                                return;
                            } catch (RuntimeException failure) {
                                StreamProvider.clear(owner, request.getData());
                            }
                        }
                        new AlertDialog.Builder(owner)
                                .setTitle("Cannot stream")
                                .setMessage(
                                        "Use a direct video link with byte ranges and no redirects."
                                            + " Check your connection and Preview availability, or"
                                            + " open a saved file.")
                                .setPositiveButton("OK", null)
                                .show();
                    }
                };
        owner.pendingStream = progress;
        progress.setOnCancelListener(
                d -> {
                    if (owner.pendingStream == progress) owner.pendingStream = null;
                    task.cancel(true);
                });
        progress.show();
        task.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }
}
