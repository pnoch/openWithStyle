package org.openwithstyle.selector.test;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.provider.OpenableColumns;

public class Files extends ContentProvider {
    public boolean onCreate() {
        return true;
    }

    public Cursor query(Uri u, String[] p, String s, String[] a, String sort) {
        MatrixCursor c = new MatrixCursor(new String[] {OpenableColumns.DISPLAY_NAME});
        c.addRow(new String[] {"Example.pdf"});
        return c;
    }

    public String getType(Uri u) {
        return "application/pdf";
    }

    public Uri insert(Uri u, ContentValues v) {
        return null;
    }

    public int update(Uri u, ContentValues v, String s, String[] a) {
        return 0;
    }

    public int delete(Uri u, String s, String[] a) {
        return 0;
    }
}
