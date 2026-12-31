package com.aboutmycode.betteropenwith;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.util.Base64;

import java.io.*;
import java.lang.ref.WeakReference;

/** Selector-only overrides. Store a small thumbnail, never a grant or source URI. */
final class CustomIcons {
    private static final int REQUEST = 330;
    private static final int[] SYMBOLS = {
        0,
        android.R.drawable.ic_media_play,
        android.R.drawable.ic_menu_compass,
        android.R.drawable.ic_menu_save,
        android.R.drawable.ic_menu_gallery
    };
    private final Surface owner;
    private final SharedPreferences prefs;
    private final Runnable refresh;
    private String pending;

    CustomIcons(Surface owner, Bundle state, Runnable refresh) {
        this.owner = owner;
        this.refresh = refresh;
        prefs = owner.getSharedPreferences("customIcons", Context.MODE_PRIVATE);
        if (state != null) pending = state.getString("pendingIcon");
    }

    void save(Bundle state) {
        state.putString("pendingIcon", pending);
    }

    Drawable get(String key) {
        String value = prefs.getString(key, "");
        if (value.isEmpty()) return null;
        if (value.length() == 1) {
            Drawable icon =
                    owner.getResources().getDrawable(SYMBOLS[Integer.parseInt(value)]).mutate();
            icon.setColorFilter(owner.accent, PorterDuff.Mode.SRC_IN);
            return icon;
        }
        byte[] data = Base64.decode(value, Base64.NO_WRAP);
        Bitmap image = BitmapFactory.decodeByteArray(data, 0, data.length);
        return image == null ? null : new BitmapDrawable(owner.getResources(), image);
    }

    void choose(String key, String pkg) {
        new AlertDialog.Builder(owner)
                .setTitle("Custom icon · " + pkg)
                .setItems(
                        new String[] {
                            "Original icon", "Play", "Browser", "Save", "Gallery", "Choose image"
                        },
                        (d, i) -> {
                            if (i < SYMBOLS.length) {
                                prefs.edit()
                                        .putString(key, i == 0 ? null : String.valueOf(i))
                                        .apply();
                                refresh.run();
                                return;
                            }
                            pending = key;
                            Intent pick =
                                    new Intent(
                                                    Build.VERSION.SDK_INT >= 19
                                                            ? Intent.ACTION_OPEN_DOCUMENT
                                                            : Intent.ACTION_GET_CONTENT)
                                            .addCategory(Intent.CATEGORY_OPENABLE)
                                            .setType("image/*");
                            try {
                                owner.startActivityForResult(pick, REQUEST);
                            } catch (RuntimeException unavailable) {
                                pending = null;
                                owner.notice("No image picker available");
                            }
                        })
                .show();
    }

    void result(int request, int result, Intent data) {
        if (request != REQUEST || pending == null) return;
        String key = pending;
        pending = null;
        if (result != android.app.Activity.RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null
                || !"content".equals(uri.getScheme())
                || uri.getAuthority() == null
                || uri.getAuthority().startsWith(owner.getPackageName() + ".")) {
            owner.notice("Choose an image from a document provider");
            return;
        }
        load(
                owner.getApplicationContext().getContentResolver(),
                uri,
                key,
                new WeakReference<>(this));
    }

    private static void load(
            ContentResolver resolver, Uri uri, String key, WeakReference<CustomIcons> target) {
        new AsyncTask<Void, Void, String>() {
            protected String doInBackground(Void... unused) {
                try {
                    return thumbnail(resolver, uri);
                } catch (IOException | RuntimeException invalid) {
                    return null;
                }
            }

            protected void onPostExecute(String value) {
                CustomIcons icons = target.get();
                if (icons == null
                        || icons.owner.isFinishing()
                        || icons.owner.isChangingConfigurations()) return;
                if (value == null)
                    icons.owner.notice("Choose a valid image up to 4 MiB and 4096 pixels per side");
                else {
                    icons.prefs.edit().putString(key, value).apply();
                    icons.refresh.run();
                }
            }
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    private static String thumbnail(ContentResolver resolver, Uri uri) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) return null;
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                if (bytes.size() + n > 4 * 1024 * 1024) return null;
                bytes.write(buffer, 0, n);
            }
        }
        byte[] data = bytes.toByteArray();
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, options);
        int side = Math.max(options.outWidth, options.outHeight);
        if (side > 4096 || side <= 0) return null;
        options.inJustDecodeBounds = false;
        options.inSampleSize = 1;
        while (side / options.inSampleSize > 256) options.inSampleSize *= 2;
        Bitmap image = BitmapFactory.decodeByteArray(data, 0, data.length, options);
        if (image == null) return null;
        float factor = 128f / Math.max(image.getWidth(), image.getHeight());
        Bitmap small =
                Bitmap.createScaledBitmap(
                        image,
                        Math.max(1, Math.round(image.getWidth() * factor)),
                        Math.max(1, Math.round(image.getHeight() * factor)),
                        true);
        bytes.reset();
        if (!small.compress(Bitmap.CompressFormat.PNG, 100, bytes)) return null;
        return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);
    }
}
