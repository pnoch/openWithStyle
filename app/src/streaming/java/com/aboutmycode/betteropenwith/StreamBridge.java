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
    static void addDiagnostics(Surface owner, android.widget.LinearLayout layout) {
        if (Build.VERSION.SDK_INT < 26) return;
        owner.spaced(layout, owner.button("Preview cache", v -> StreamProvider.manage(owner)));
        owner.spaced(
                layout,
                owner.button(
                        "Stream diagnostics",
                        v -> {
                            StreamReport last = StreamReport.latest;
                            AlertDialog.Builder report =
                                    new AlertDialog.Builder(owner)
                                            .setTitle("Stream diagnostics")
                                            .setMessage(
                                                    last == null
                                                            ? "No stream in this process yet."
                                                            : last.summary())
                                            .setNeutralButton(
                                                    "Test sample", (d, i) -> sample(owner))
                                            .setPositiveButton("Close", null);
                            if (StreamProvider.hasDownload())
                                report.setNegativeButton(
                                        "Delete file",
                                        (d, i) -> StreamProvider.deleteDownload(owner));
                            report.show();
                        }));
    }

    private static void sample(Surface owner) {
        new AlertDialog.Builder(owner)
                .setTitle("Test the streaming bridge?")
                .setMessage(
                        "Open the bundled MP4 in Huawei Preview through the same virtual file. No"
                                + " network is used. This replaces the current stream and report.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Open",
                        (d, i) -> {
                            try (java.io.InputStream in = owner.getAssets().open("sample.mp4")) {
                                VideoSource source = new VideoSource(in);
                                StreamReport.latest = source.report;
                                if (!launch(owner, source, request(source)))
                                    owner.notice("Preview unavailable");
                            } catch (IOException unavailable) {
                                owner.notice("Sample unavailable");
                            }
                        })
                .show();
    }

    private static Intent request(VideoSource source) {
        Uri local =
                new Uri.Builder()
                        .scheme("content")
                        .authority(BuildConfig.APPLICATION_ID + ".stream")
                        .appendPath(UUID.randomUUID().toString())
                        .appendPath(source.filename)
                        .build();
        return request(source, local);
    }

    private static Intent request(VideoSource source, Uri local) {
        Intent request =
                new Intent(Intent.ACTION_VIEW)
                        .setDataAndType(local, source.mime)
                        .setPackage(HuaweiEntry.FRAMEWORK)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (Build.VERSION.SDK_INT >= 16) request.setClipData(ClipData.newRawUri("Preview", local));
        return request;
    }

    private static boolean launch(Surface owner, VideoSource source, Intent request) {
        String preview = HuaweiEntry.PREVIEW.activity;
        if (!HuaweiChecks.matches(owner, request, preview)) {
            source.report.failure = "Preview handler unavailable";
            return false;
        }
        StreamProvider.publish(owner, request.getData(), source);
        return open(owner, source, request);
    }

    private static boolean open(Surface owner, VideoSource source, Intent request) {
        try {
            owner.startActivity(
                    new Intent(request)
                            .setClassName(HuaweiEntry.FRAMEWORK, HuaweiEntry.PREVIEW.activity)
                            .putExtra(Resolver.MARKER, true));
            source.report.launched = true;
            return true;
        } catch (RuntimeException failure) {
            StreamProvider.clear(owner, request.getData());
            source.report.failure = "Launch rejected";
            return false;
        }
    }

    static boolean addActions(
            FileHandlerActivity owner,
            Uri uri,
            String mime,
            java.util.Map<String, Runnable> options) {
        if (Build.VERSION.SDK_INT < 26) return false;
        VideoSource source;
        try {
            source = new VideoSource(uri.toString(), mime);
        } catch (IOException | URISyntaxException | RuntimeException invalid) {
            return false;
        }
        Intent request = request(source);
        if (!HuaweiChecks.matches(owner, request, HuaweiEntry.PREVIEW.activity)) return false;
        options.put(SystemTools.DOWNLOAD_PREVIEW, () -> confirm(owner, uri, mime, true));
        if (mime.startsWith("video/"))
            options.put("Stream to Huawei Preview", () -> confirm(owner, uri, mime, false));
        return true;
    }

    private static void confirm(FileHandlerActivity owner, Uri uri, String mime, boolean download) {
        // Each retry needs its own URI, cancellation state and temporary file.
        VideoSource source;
        try {
            source = new VideoSource(uri.toString(), mime);
        } catch (IOException | URISyntaxException | RuntimeException invalid) {
            owner.notice("Unsupported Preview link");
            return;
        }
        Intent request = request(source);
        if (!HuaweiChecks.matches(owner, request, HuaweiEntry.PREVIEW.activity)) {
            owner.notice("Preview unavailable");
            return;
        }
        String warning =
                "http".equals(uri.getScheme())
                        ? "\n"
                              + "HTTP is unencrypted. Anyone on the network may read or change the"
                              + " file and link."
                        : "";
        String message =
                "Connect to "
                        + source.origin()
                        + " using the full link, including tokens?"
                        + warning
                        + "\n\n";
        if (download) {
            VideoSource cached = StreamProvider.cachedSource(uri, mime);
            AlertDialog.Builder dialog = new AlertDialog.Builder(owner);
            if (cached != null) {
                message =
                        "Open the saved copy offline? It may be out of date. The original cleanup"
                            + " timer still applies.\n\n"
                            + "Download again: "
                                + message;
                dialog.setNeutralButton(
                        "Open cached",
                        (d, i) -> {
                            if (cached != StreamProvider.cachedSource(uri, mime)) {
                                owner.notice("Cached file unavailable");
                                return;
                            }
                            Intent local = request(cached, StreamProvider.cachedUri(cached));
                            if (!HuaweiChecks.matches(owner, local, HuaweiEntry.PREVIEW.activity)) {
                                owner.notice("Cached file or Preview unavailable");
                                return;
                            }
                            StreamReport.latest = cached.report;
                            cached.report.reused = true;
                            cached.report.launched =
                                    cached.report.queried =
                                            cached.report.requested = cached.report.opened = false;
                            cached.report.failure = null;
                            if (!open(owner, cached, local)) owner.notice("Preview unavailable");
                        });
            }
            dialog.setTitle("Download for Preview?")
                    .setMessage(
                            message
                                    + "Download the whole file (up to 4 GiB) to"
                                    + " private cache and open it read-only in Huawei"
                                    + " Preview. Keep this window open. This replaces"
                                    + " the previous file. The copy is deleted after "
                                    + StreamProvider.lifetime(owner)
                                    + ", on replacement or at next startup.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton(
                            cached == null ? "Download" : "Download again",
                            (d, i) -> {
                                source.report.download = true;
                                prepare(owner, source, request);
                            })
                    .show();
        } else {
            new AlertDialog.Builder(owner)
                    .setTitle("Stream to Huawei Preview?")
                    .setMessage(
                            message
                                    + "Preview gets temporary read access to the video."
                                    + " This uses data and replaces any previous"
                                    + " stream. Playback is experimental.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Stream", (d, i) -> prepare(owner, source, request))
                    .show();
        }
    }

    private static void prepare(FileHandlerActivity owner, VideoSource source, Intent request) {
        StreamReport.latest = source.report;
        boolean download = source.report.download;
        ProgressDialog progress = new ProgressDialog(owner);
        if (download) {
            progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
            progress.setMax(100);
            progress.setMessage("Downloading for Huawei Preview…");
            long started = SystemClock.elapsedRealtime();
            Handler handler = new Handler(Looper.getMainLooper());
            handler.postDelayed(
                    new Runnable() {
                        public void run() {
                            if (!progress.isShowing()) return;
                            long done = source.report.bytes.get();
                            long total = source.length;
                            long elapsed = Math.max(1, SystemClock.elapsedRealtime() - started);
                            if (done > 0 && total > done) {
                                long rate = Math.max(1, done * 1000 / elapsed);
                                long seconds = (total - done + rate - 1) / rate;
                                progress.setMessage(
                                        "Downloading for Huawei Preview…\n"
                                                + android.text.format.Formatter.formatShortFileSize(
                                                        owner, done)
                                                + " / "
                                                + android.text.format.Formatter.formatShortFileSize(
                                                        owner, total)
                                                + "\n"
                                                + android.text.format.Formatter.formatShortFileSize(
                                                        owner, rate)
                                                + "/s · "
                                                + android.text.format.DateUtils.formatElapsedTime(
                                                        seconds)
                                                + " remaining (est.)");
                            }
                            handler.postDelayed(this, 1000);
                        }
                    },
                    500);
            progress.setButton(
                    ProgressDialog.BUTTON_NEGATIVE, "Cancel", (d, i) -> progress.cancel());
        } else progress.setMessage("Checking video range support…");
        AsyncTask<Void, Integer, Boolean> task =
                new AsyncTask<Void, Integer, Boolean>() {
                    private int previous = -1;

                    protected void onProgressUpdate(Integer... percent) {
                        if (progress.isShowing()) progress.setProgress(percent[0]);
                    }

                    protected void onCancelled(Boolean ready) {
                        source.discard();
                    }

                    protected Boolean doInBackground(Void... unused) {
                        try {
                            if (download) {
                                source.download(
                                        owner.getCacheDir(),
                                        (done, total) -> {
                                            if (isCancelled())
                                                throw new java.io.InterruptedIOException();
                                            int percent = (int) (100 * done / total);
                                            if (previous != percent)
                                                publishProgress(previous = percent);
                                        });
                            } else source.probe();
                            return true;
                        } catch (IOException | RuntimeException unavailable) {
                            source.discard();
                            if (source.report.failure == null)
                                source.report.failure =
                                        download
                                                ? "Download interrupted or incomplete"
                                                : "Initial video range unavailable";
                            return false;
                        }
                    }

                    protected void onPostExecute(Boolean ready) {
                        if (owner.isFinishing()
                                || owner.pendingStream != progress
                                || !progress.isShowing()) {
                            source.discard();
                            return;
                        }
                        owner.pendingStream = null;
                        progress.dismiss();
                        if (ready && launch(owner, source, request)) return;
                        source.discard();
                        new AlertDialog.Builder(owner)
                                .setTitle(download ? "Cannot download" : "Cannot stream")
                                .setMessage(
                                        download
                                                ? source.report.failure
                                                        + ". Use a direct file link without"
                                                        + " redirects and check available space."
                                                : "Use a direct video link with byte ranges and no"
                                                        + " redirects. Check your connection and"
                                                        + " Preview availability, or open a saved"
                                                        + " file.")
                                .setPositiveButton("OK", null)
                                .show();
                    }
                };
        owner.pendingStream = progress;
        progress.setOnCancelListener(
                d -> {
                    if (owner.pendingStream == progress) owner.pendingStream = null;
                    source.report.failure = "Cancelled";
                    task.cancel(true);
                });
        progress.show();
        task.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }
}
