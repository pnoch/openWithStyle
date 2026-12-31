package app.openwithstyle.selector.test;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

public class Player extends Activity {
    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        if (i.getBooleanExtra("editor", false)) {
            android.widget.EditText editor = new android.widget.EditText(this);
            setContentView(editor);
            editor.requestFocus();
            return;
        }
        TextView v = new TextView(this);
        v.setText("Invalid request");
        if (Intent.ACTION_VIEW.equals(i.getAction())
                && "http://172.20.0.9:18080/sample/play.html?key=%2B&key=a+b#full"
                        .equals(i.getDataString())) v.setText("Exact HTML delivered");
        if (i.getData() != null
                && "app.openwithstyle.selector.stream".equals(i.getData().getAuthority())) {
            try (android.os.ParcelFileDescriptor fd =
                            getContentResolver().openFileDescriptor(i.getData(), "r");
                    java.io.FileInputStream in =
                            new java.io.FileInputStream(fd.getFileDescriptor());
                    android.database.Cursor cursor =
                            getContentResolver().query(i.getData(), null, null, null, null)) {
                if (!cursor.moveToFirst()
                        || !i.getType().equals(getContentResolver().getType(i.getData()))
                        || (i.getFlags() & 3) != 1
                        || i.getDataString().contains("signature")
                        || i.getData().getQuery() != null) throw new java.io.IOException();
                long length = cursor.getLong(cursor.getColumnIndexOrThrow("_size"));
                if (!"video/mp4".equals(i.getType())) {
                    String name = cursor.getString(cursor.getColumnIndexOrThrow("_display_name"));
                    if (length != 2510000 || in.read() != 0 || in.read() != 1)
                        throw new java.io.IOException();
                    v.setText("Received " + i.getType() + " " + name);
                    setContentView(v);
                    return;
                }
                if (length == 9800) {
                    in.getChannel().position(4);
                    if (new java.io.DataInputStream(in).readInt() != 0x66747970)
                        throw new java.io.IOException();
                    v.setText("Offline bridge sample verified");
                    setContentView(v);
                    return;
                }
                if (length != 2510000) throw new java.io.IOException();
                for (int offset : new int[] {0, 2509999, 1025, 32768}) {
                    in.getChannel().position(offset);
                    if (in.read() != offset % 251) throw new java.io.IOException();
                }
                String path = android.system.Os.readlink("/proc/self/fd/" + fd.getFd());
                v.setText(
                        path.contains("/cache/preview-video/")
                                ? "Regular file verified"
                                : "Seekable stream verified");
            } catch (Exception failure) {
                v.setText(failure.getClass().getSimpleName());
            }
        }
        if (Intent.ACTION_CHOOSER.equals(i.getAction())) {
            Intent inner = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (inner != null
                    && Intent.ACTION_VIEW.equals(inner.getAction())
                    && Sender.URL.equals(inner.getDataString())
                    && !inner.hasExtra("fixture")) {
                v.setText("Chooser URL delivered");
            }
            if (inner != null
                    && Intent.ACTION_VIEW.equals(inner.getAction())
                    && inner.getData() != null
                    && inner.getClipData() != null
                    && i.getClipData() != null
                    && inner.getData().equals(i.getClipData().getItemAt(0).getUri())
                    && inner.getData().equals(inner.getClipData().getItemAt(0).getUri())
                    && (inner.getFlags() & 3) == 1
                    && (i.getFlags() & 3) == 1
                    && "app.openwithstyle.selector.samples"
                            .equals(inner.getData().getAuthority())) {
                try (java.io.InputStream in =
                        getContentResolver().openInputStream(inner.getData())) {
                    if (in.read() >= 0) v.setText("Chooser read " + inner.getType());
                } catch (java.io.IOException ignored) {
                    v.setText("Chooser read failed");
                }
            }
        }
        if (i.getData() != null
                && "app.openwithstyle.selector.samples".equals(i.getData().getAuthority())
                && (i.getFlags() & 3) == 1
                && i.getType().equals(getContentResolver().getType(i.getData()))) {
            try (java.io.InputStream stream = getContentResolver().openInputStream(i.getData())) {
                if (stream.read(new byte[128]) == 128) v.setText("Read sample " + i.getType());
            } catch (java.io.IOException ignored) {
                v.setText("Unreadable sample");
            }
        }
        if (i.getIntExtra("fixture", 0) == 42 && Intent.ACTION_VIEW.equals(i.getAction())) {
            if (Sender.URL.equals(i.getDataString()) && i.getType() == null)
                v.setText("Original delivered");
            if (Sender.URL.equals(i.getDataString()) && "audio/*".equals(i.getType()))
                v.setText("Audio delivered");
            if (Sender.URL.equals(i.getDataString()) && "video/mp4".equals(i.getType()))
                v.setText("Exact delivery");
            if (Sender.PDF.equals(i.getDataString())
                    && "application/pdf".equals(i.getType())
                    && i.getClipData() != null
                    && i.getData().equals(i.getClipData().getItemAt(0).getUri())
                    && (i.getFlags() & 1) == 1) v.setText("Grant delivered");
        }
        if (!i.hasExtra("fixture")) {
            if (Intent.ACTION_VIEW.equals(i.getAction())
                    && i.getType() == null
                    && "https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test17?x=%2F&x=a+b#assets"
                            .equals(i.getDataString())) v.setText("Exact page delivered");
            if (Intent.ACTION_VIEW.equals(i.getAction())
                    && i.getType() == null
                    && "https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test16/OpenWithStyle-2.0.0-test16.apk?x=%2F&x=a+b#part"
                            .equals(i.getDataString())) v.setText("Exact download delivered");
            if (Intent.ACTION_VIEW.equals(i.getAction())
                    && Sender.URL.equals(i.getDataString())
                    && i.getType() == null) v.setText("Untyped URL delivered");
            if (Intent.ACTION_SEND.equals(i.getAction())
                    && Sender.URL.equals(i.getStringExtra(Intent.EXTRA_TEXT)))
                v.setText("Share delivered");
            if (Intent.ACTION_VIEW.equals(i.getAction())
                    && Sender.URL.equals(i.getDataString())
                    && "video/mp4".equals(i.getType())) v.setText("System URL delivered");
            if ("owstest".equals(i.getScheme())
                    && Sender.URL.equals(i.getData().getLastPathSegment()))
                v.setText("Shortcut delivered");
            if (Intent.ACTION_VIEW.equals(i.getAction())
                    && Sender.PDF.equals(i.getDataString())
                    && "application/pdf".equals(i.getType())
                    && (i.getFlags() & 3) == 1) v.setText("System file delivered");
        }
        setContentView(v);
    }
}
