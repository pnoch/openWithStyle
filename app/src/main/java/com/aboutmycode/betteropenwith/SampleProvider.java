package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.*;

/** Only the four fixed public examples can be opened, even with a URI grant. */
public final class SampleProvider extends ContentProvider {
    private static final String AUTHORITY = BuildConfig.APPLICATION_ID + ".samples";

    private enum Sample {
        PDF("Pdf", "pdf", "application/pdf"),
        VIDEO("Video", "mp4", "video/mp4"),
        AUDIO("Audio", "mp3", "audio/mpeg"),
        IMAGE("Image", "jpg", "image/jpeg");
        final String alias, file, mime;
        final Uri uri;

        Sample(String alias, String ext, String mime) {
            this.alias = alias;
            this.file = "sample." + ext;
            this.mime = mime;
            uri = Uri.parse("content://" + AUTHORITY + "/" + file);
        }
    }

    static void show(Surface activity) {
        new AlertDialog.Builder(activity)
                .setTitle("Local samples · Audio plays a tone")
                .setItems(
                        new String[] {"PDF", "Video", "Audio", "Image"},
                        (d, i) -> {
                            Sample sample = Sample.values()[i];
                            Intent open =
                                    new Intent(Intent.ACTION_VIEW)
                                            .setDataAndType(sample.uri, sample.mime)
                                            .setClassName(
                                                    activity,
                                                    "com.aboutmycode.openwith.app."
                                                            + sample.alias
                                                            + "FileHandlerActivity")
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            activity.startActivity(open);
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static Sample find(Uri uri) {
        for (Sample sample : Sample.values()) if (sample.uri.equals(uri)) return sample;
        return null;
    }

    static boolean isSample(Uri uri) {
        return find(uri) != null;
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        Sample sample = find(uri);
        return sample == null ? null : sample.mime;
    }

    @Override
    public MatrixCursor query(
            Uri uri, String[] projection, String selection, String[] args, String sort) {
        Sample sample = find(uri);
        if (sample == null) return null;
        if (projection == null)
            projection = new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cursor = new MatrixCursor(projection);
        MatrixCursor.RowBuilder row = cursor.newRow();
        for (String key : projection) {
            if (OpenableColumns.DISPLAY_NAME.equals(key)) row.add(sample.file);
            else if (OpenableColumns.SIZE.equals(key)) {
                try (InputStream stream = getContext().getAssets().open(sample.file)) {
                    row.add(stream.available());
                } catch (IOException unavailable) {
                    row.add(null);
                }
            } else row.add(null);
        }
        return cursor;
    }

    @Override
    public synchronized ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        Sample sample = find(uri);
        if (sample == null || !"r".equals(mode)) throw new FileNotFoundException();
        // A standalone descriptor lets players seek without reading other APK assets.
        File file =
                new File(getContext().getCacheDir(), BuildConfig.VERSION_CODE + "-" + sample.file);
        if (!file.exists()) {
            File temp = new File(file.getPath() + ".tmp");
            try (InputStream in = getContext().getAssets().open(sample.file);
                    OutputStream out = new FileOutputStream(temp)) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            } catch (IOException unavailable) {
                throw new FileNotFoundException();
            }
            if (!temp.renameTo(file)) throw new FileNotFoundException();
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int update(Uri uri, ContentValues values, String where, String[] args) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int delete(Uri uri, String where, String[] args) {
        throw new UnsupportedOperationException();
    }
}
