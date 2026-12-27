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
        if (i.getIntExtra("fixture", 0) == 42 && Intent.ACTION_VIEW.equals(i.getAction())) {
            if (Sender.URL.equals(i.getDataString()) && "video/mp4".equals(i.getType()))
                v.setText("Exact delivery");
            if (Sender.PDF.equals(i.getDataString())
                    && "application/pdf".equals(i.getType())
                    && i.getClipData() != null
                    && i.getData().equals(i.getClipData().getItemAt(0).getUri())
                    && (i.getFlags() & 1) == 1) v.setText("Grant delivered");
        }
        setContentView(v);
    }
}
