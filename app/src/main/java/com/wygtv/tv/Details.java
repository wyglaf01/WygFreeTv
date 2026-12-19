package com.wygtv.tv;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The movie / series page: poster and title with Play (or Episodes), Favorite and My List. It shows the list's own
 * poster at once, then the provider's (from get_vod_info / get_series_info) when that answers.
 */
final class Details {
    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> IMAGES = new LruCache<String, Bitmap>(32 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };

    private Details() { }

    /**
     * Opens the details of a movie ("vod") or series row. {@code category} and {@code list} are where it was picked,
     * so Back (and the player's Back) return to the same row.
     */
    static void open(MainActivity a, String type, JSONObject item, String category, JSONArray list) {
        boolean series = type.equals("series");
        String id = item.optString(series ? "series_id" : "stream_id");
        String name = item.optString("name", "Untitled");
        String ext = item.optString("container_extension", "mp4");
        Runnable reopen = () -> open(a, type, item, category, list);

        a.detailsType = type;
        a.mode = "details";
        a.detailsBack = () -> { a.resumeCategory = category; a.resumeStreamId = id; a.browse(type); };
        a.shell(series ? "SERIES" : "MOVIES");
        final int generation = a.screenGeneration;

        LinearLayout row = new LinearLayout(a);
        row.setPadding(a.dp(12), a.dp(4), a.dp(12), 0);
        a.body.addView(row, new LinearLayout.LayoutParams(0, -1, 1));
        ImageView poster = new ImageView(a);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        poster.setBackground(a.bg(a.PANEL));
        poster.setClipToOutline(true);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(a.dp(220), a.dp(330));
        plp.setMargins(0, a.dp(6), a.dp(28), 0);
        row.addView(poster, plp);

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        row.addView(col, new LinearLayout.LayoutParams(0, -1, 1));

        TextView title = text(a, col, 32, Theme.TEXT);
        title.setTypeface(null, Typeface.BOLD);

        LinearLayout buttons = new LinearLayout(a);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.setMargins(0, a.dp(10), 0, a.dp(8));
        col.addView(buttons, blp);
        String progress = series ? Watch.summary(Watch.load(a, id)) : "";
        TextView play = action(a, buttons, series ? (progress.isEmpty() ? "☰  Episodes" : "▶  Episodes  •  " + progress) : "▶  Play", () -> {
            if (series) { a.episodesBack = reopen; Episodes.show(a, id, name); return; }
            a.playerReturn = reopen;
            a.zapList = list;
            a.play("vod", id, ext, name);
        });
        TextView[] fav = new TextView[1], mine = new TextView[1];
        fav[0] = action(a, buttons, favLabel(a, type, id), () -> {
            a.toggleFavorite(type, id, name, ext);
            fav[0].setText(favLabel(a, type, id));
        });
        mine[0] = action(a, buttons, listLabel(a, type, id), () -> {
            boolean added = a.toggleMyList(type, item);
            mine[0].setText(listLabel(a, type, id));
            Toast.makeText(a, added ? "Added to My List" : "Removed from My List", Toast.LENGTH_SHORT).show();
        });

        JSONObject[] shown = {ProviderInfo.fromProvider(item, null)};
        Runnable render = () -> {
            title.setText(shown[0].optString("title", name));
            image(poster, shown[0].optString("poster"), a.dp(220), generation, a);
        };
        render.run();
        play.requestFocus();

        if (a.library.activeIsM3u()) return;
        a.apiQuiet((series ? "get_series_info&series_id=" : "get_vod_info&vod_id=") + a.enc(id), answer -> {
            if (generation != a.screenGeneration || answer == null) return;
            shown[0] = ProviderInfo.fromProvider(item, answer);
            render.run();
        });
    }

    private static String favLabel(MainActivity a, String type, String id) { return a.isFavorite(type, id) ? "★  Favorite" : "☆  Add Favorite"; }

    private static String listLabel(MainActivity a, String type, String id) { return a.inMyList(type, id) ? "✓  My List" : "＋  My List"; }

    private static TextView action(MainActivity a, LinearLayout parent, String label, Runnable r) {
        TextView v = a.button(label, parent, r);
        v.setTextSize(19);
        v.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(0, a.dp(4), a.dp(14), a.dp(4));
        v.setLayoutParams(lp);
        v.setMinWidth(a.dp(170));
        return v;
    }

    private static TextView text(MainActivity a, LinearLayout parent, int size, int color) {
        TextView t = a.label("", size);
        t.setTextColor(color);
        t.setGravity(Gravity.START);
        t.setPadding(a.dp(8), a.dp(3), a.dp(8), a.dp(3));
        parent.addView(t, new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    // ------------------------------------------------------------------ images

    /** Loads a poster / backdrop into the view, scaled down to about maxWidth pixels; later calls on the view win. */
    static void image(ImageView v, String url, int maxWidth, int generation, MainActivity a) {
        if (url == null || url.isEmpty()) return;
        if (url.equals(v.getTag())) return;
        v.setTag(url);
        Bitmap cached = IMAGES.get(url);
        if (cached != null) { v.setImageBitmap(cached); return; }
        POOL.execute(() -> {
            Bitmap b = download(a.getCacheDir(), url, maxWidth);
            if (b == null) return;
            IMAGES.put(url, b);
            UI.post(() -> { if (url.equals(v.getTag()) && generation == a.screenGeneration) v.setImageBitmap(b); });
        });
    }

    /** Downloads (or reads from the disk cache) an image, shrunk to about maxWidth pixels. */
    private static Bitmap download(java.io.File cacheDir, String url, int maxWidth) {
        java.io.File disk = new java.io.File(cacheDir, "posters/" + M3u.idFor(url + "|" + maxWidth) + ".jpg");
        if (disk.exists()) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap b = BitmapFactory.decodeFile(disk.getAbsolutePath(), o);
            if (b != null) return b;
        }
        try {
            HttpURLConnection conn = Library.open(url, 15000);
            byte[] bytes;
            try (InputStream in = conn.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) != -1) { out.write(buf, 0, n); if (out.size() > 8_000_000) return null; }
                bytes = out.toByteArray();
            } finally { conn.disconnect(); }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
            int sample = 1;
            while (o.outWidth / (sample * 2) >= maxWidth) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap b = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
            if (b == null) return null;
            if (b.getWidth() > maxWidth * 3 / 2) b = Bitmap.createScaledBitmap(b, maxWidth, Math.max(1, b.getHeight() * maxWidth / b.getWidth()), true);
            java.io.File dir = disk.getParentFile();
            if (dir != null) dir.mkdirs();
            try (java.io.OutputStream out = new java.io.FileOutputStream(disk)) { b.compress(Bitmap.CompressFormat.JPEG, 88, out); } catch (Exception ignored) { }
            return b;
        } catch (Throwable e) {
            return null;
        }
    }
}
