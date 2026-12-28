package org.openwithstyle.selector.test;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

public class Player extends Activity {
    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        TextView v = new TextView(this);
        v.setText("Invalid request");
        if (Intent.ACTION_CHOOSER.equals(i.getAction())) {
            Intent inner = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (inner != null
                    && Intent.ACTION_VIEW.equals(inner.getAction())
                    && Sender.URL.equals(inner.getDataString())
                    && !inner.hasExtra("fixture")) {
                v.setText("Chooser URL delivered");
            }
        }
        if (i.getData() != null
                && "org.openwithstyle.selector.samples".equals(i.getData().getAuthority())
                && (i.getFlags() & 3) == 1
                && i.getType().equals(getContentResolver().getType(i.getData()))) {
            try (java.io.InputStream stream = getContentResolver().openInputStream(i.getData())) {
                if (stream.read(new byte[128]) == 128) v.setText("Read sample " + i.getType());
            } catch (java.io.IOException ignored) {
                v.setText("Unreadable sample");
            }
        }
        if (i.getIntExtra("fixture", 0) == 42 && Intent.ACTION_VIEW.equals(i.getAction())) {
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
