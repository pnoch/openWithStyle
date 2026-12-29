package com.aboutmycode.betteropenwith;

import android.content.*;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.*;
import android.os.storage.StorageManager;
import android.provider.OpenableColumns;
import android.system.ErrnoException;
import android.system.OsConstants;

import java.io.*;
import java.util.concurrent.Semaphore;

/** One in-memory session. The URI contains neither the remote address nor the original name. */
public final class StreamProvider extends ContentProvider {
    private static final long LIFETIME = 4 * 60 * 60 * 1000L;
    private static final Semaphore slots = new Semaphore(4);
    private static Uri current;
    private static VideoSource video;
    private static long expires;

    static synchronized void publish(Context context, Uri uri, VideoSource source) {
        Context app = context.getApplicationContext();
        if (current != null) clear(app, current);
        current = uri;
        video = source;
        expires = SystemClock.elapsedRealtime() + LIFETIME;
        new Handler(Looper.getMainLooper()).postDelayed(() -> clear(app, uri), LIFETIME);
    }

    static synchronized void clear(Context context, Uri uri) {
        if (!uri.equals(current)) return;
        current = null;
        video.discard();
        video = null;
        context.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }

    static synchronized boolean hasDownload() {
        return video != null && video.cached != null;
    }

    static synchronized void deleteDownload(Context context) {
        if (hasDownload()) clear(context, current);
    }

    private static synchronized VideoSource find(Uri uri) {
        return uri.equals(current) && SystemClock.elapsedRealtime() < expires ? video : null;
    }

    public boolean onCreate() {
        return true;
    }

    public String getType(Uri uri) {
        VideoSource source = find(uri);
        return source == null ? null : source.mime;
    }

    public MatrixCursor query(
            Uri uri, String[] projection, String selection, String[] args, String sort) {
        VideoSource source = find(uri);
        if (source == null) return null;
        source.report.queried = true;
        if (projection == null)
            projection = new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor result = new MatrixCursor(projection);
        MatrixCursor.RowBuilder row = result.newRow();
        for (String key : projection) {
            if (OpenableColumns.DISPLAY_NAME.equals(key)) row.add(source.filename);
            else if (OpenableColumns.SIZE.equals(key)) row.add(source.length);
            else row.add(null);
        }
        return result;
    }

    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        VideoSource source = find(uri);
        if (Build.VERSION.SDK_INT < 26 || source == null) throw new FileNotFoundException();
        source.report.requested = true;
        if ("r".equals(mode) && source.cached != null) {
            try {
                ParcelFileDescriptor descriptor =
                        ParcelFileDescriptor.open(
                                source.cached, ParcelFileDescriptor.MODE_READ_ONLY);
                source.report.opened = true;
                return descriptor;
            } catch (FileNotFoundException missing) {
                source.report.failure = "Temporary file unavailable";
                throw new FileNotFoundException();
            }
        }
        if (!"r".equals(mode) || !slots.tryAcquire()) {
            source.report.failure = "Access mode or reader limit";
            throw new FileNotFoundException();
        }
        HandlerThread worker = new HandlerThread("Video reads");
        try {
            worker.start();
            StorageManager storage =
                    (StorageManager) getContext().getSystemService(Context.STORAGE_SERVICE);
            ParcelFileDescriptor descriptor =
                    storage.openProxyFileDescriptor(
                            ParcelFileDescriptor.MODE_READ_ONLY,
                            new Reader(uri, source, worker),
                            new Handler(worker.getLooper()));
            source.report.opened = true;
            return descriptor;
        } catch (IOException | RuntimeException unavailable) {
            source.report.failure = "Proxy descriptor unavailable";
            worker.quit();
            slots.release();
            throw new FileNotFoundException();
        }
    }

    @android.annotation.TargetApi(26)
    private static final class Reader extends ProxyFileDescriptorCallback {
        private final Uri uri;
        private final VideoSource source;
        private final HandlerThread worker;
        private final byte[] block = new byte[512 * 1024];
        private long start;
        private int valid;

        Reader(Uri uri, VideoSource source, HandlerThread worker) {
            this.uri = uri;
            this.source = source;
            this.worker = worker;
        }

        public long onGetSize() {
            return source.length;
        }

        public int onRead(long offset, int size, byte[] data) throws ErrnoException {
            source.report.reads.incrementAndGet();
            if (offset < 0 || find(uri) != source)
                throw new ErrnoException("read", OsConstants.EIO);
            int copied = 0;
            try {
                while (copied < size && offset < source.length) {
                    if (offset < start || offset >= start + valid) {
                        start = offset;
                        valid = 0;
                        int n = (int) Math.min(block.length, source.length - start);
                        valid = source.read(start, block, n);
                    }
                    int pos = (int) (offset - start);
                    int n = Math.min(size - copied, valid - pos);
                    System.arraycopy(block, pos, data, copied, n);
                    offset += n;
                    copied += n;
                }
                if (find(uri) != source) throw new IOException();
                source.report.bytes.addAndGet(copied);
                return copied;
            } catch (IOException | RuntimeException failure) {
                if (source.report.failure == null)
                    source.report.failure = "Reading video data failed";
                throw new ErrnoException("read", OsConstants.EIO);
            }
        }

        public void onRelease() {
            worker.quitSafely();
            slots.release();
        }
    }

    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    public int update(Uri uri, ContentValues values, String where, String[] args) {
        throw new UnsupportedOperationException();
    }

    public int delete(Uri uri, String where, String[] args) {
        throw new UnsupportedOperationException();
    }
}
