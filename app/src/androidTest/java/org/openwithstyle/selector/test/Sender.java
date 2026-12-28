package org.openwithstyle.selector.test;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;

public class Sender extends Activity {
    static final String URL =
            "http://10.0.0.8:8181/a.mp4?x=%2F%3D&x=a+b&signature=fake%26#fragment";
    static final String PDF = "content://org.openwithstyle.selector.test.files/12";

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        if (getIntent().getBooleanExtra("share", false)) {
            startActivity(
                    new Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .setPackage("org.openwithstyle.selector")
                            .putExtra(Intent.EXTRA_TEXT, URL)
                            .putExtra("fixture", 42));
            finish();
            return;
        }
        boolean pdf = getIntent().getBooleanExtra("pdf", false);
        Uri uri = Uri.parse(pdf ? PDF : URL);
        Intent request =
                new Intent(Intent.ACTION_VIEW).setDataAndType(uri, pdf ? "application/pdf" : null);
        request.setClassName(
                "org.openwithstyle.selector",
                "com.aboutmycode.openwith.app." + (pdf ? "Pdf" : "Video") + "FileHandlerActivity");
        request.putExtra("fixture", 42);
        if (!pdf && getIntent().getBooleanExtra("typed", false))
            request.setDataAndType(uri, "video/mp4");
        if (pdf) {
            request.setClipData(ClipData.newRawUri("fixture", uri));
            request.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        startActivity(request);
        finish();
    }
}
