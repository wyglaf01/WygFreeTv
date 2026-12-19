package com.wygtv.tv;

import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Movies and Series as a poster grid: each tile has the poster, title and year (series: where you stopped).
 */
final class PosterGrid {
    static final int PAGE = 60, COLUMNS = 5;

    private PosterGrid() { }

    static void show(MainActivity a, int ignoredOffset) {
        a.detail.removeAllViews();
        showIn(a, a.detail, a.items, true);
    }

    /** The poster grid for these items, added to box (the right-hand pane, or under the search bar). */
    static void showIn(MainActivity a, LinearLayout box, JSONArray items, boolean takeFocus) {
        boolean series = a.mode.equals("series");
        String type = a.mode, key = series ? "series_id" : "stream_id";
        // Posters are added in chunks as you scroll down, so a big category opens fast and scrolls to the end.
        int want = PAGE;
        if (a.resumeStreamId != null) {
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it != null && a.resumeStreamId.equals(it.optString(key))) { want = (i / PAGE + 1) * PAGE; break; }
            }
        }
        final int generation = a.screenGeneration, list = a.listGeneration;

        if (items.length() == 0) {
            TextView empty = a.label("Nothing here yet", 24);
            empty.setTextColor(Theme.MUTED);
            empty.setGravity(Gravity.START);
            empty.setPadding(a.dp(10), 0, a.dp(10), a.dp(6));
            box.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        }

        ScrollView sv = new ScrollView(a);
        sv.setSmoothScrollingEnabled(true);
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout grid = new LinearLayout(a);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, a.dp(4), 0, a.dp(12));
        sv.addView(grid);

        int[] shown = {0};
        Runnable[] more = new Runnable[1];
        View[] resumeTile = new View[1];
        more[0] = () -> {
            int from = shown[0], to = Math.min(items.length(), from + PAGE);
            LinearLayout row = null;
            for (int i = from; i < to; i++) {
                if (i % COLUMNS == 0) {
                    row = new LinearLayout(a);
                    grid.addView(row, new LinearLayout.LayoutParams(-1, -2));
                } else if (row == null) row = (LinearLayout) grid.getChildAt(grid.getChildCount() - 1);
                JSONObject item = items.optJSONObject(i);
                if (item == null) item = new JSONObject();
                final JSONObject it = item;
                final int index = i;
                String id = it.optString(key);
                View tile = tile(a, row, type, it, id, generation);
                tile.setOnFocusChangeListener((v, f) -> {
                    v.setScaleX(f ? 1.07f : 1f);
                    v.setScaleY(f ? 1.07f : 1f);
                    v.setBackground(a.bg(f ? Theme.FOCUS : a.PANEL));
                    v.setElevation(f ? a.dp(6) : 0);
                    if (!f) return;
                    if (index >= shown[0] - COLUMNS * 2 && shown[0] < items.length() && list == a.listGeneration) more[0].run();
                });
                if (a.resumeStreamId != null && a.resumeStreamId.equals(id)) resumeTile[0] = tile;
            }
            shown[0] = to;
            // Keep the last row's tiles the same width as the rest (spacers are removed when more posters come).
            if (to < items.length() || row == null) return;
            for (int k = row.getChildCount(); k < COLUMNS; k++) row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
        };
        while (shown[0] < Math.min(want, items.length())) more[0].run();
        a.resumeStreamId = null;
        View first = grid.getChildCount() > 0 ? ((LinearLayout) grid.getChildAt(0)).getChildAt(0) : null;
        if (resumeTile[0] != null) resumeTile[0].requestFocus();
        else if (!takeFocus) return;
        else if (first != null) first.requestFocus();
        else if (a.side.getChildCount() > a.sideFixed) a.side.getChildAt(a.sideFixed).requestFocus();
    }

    private static View tile(MainActivity a, LinearLayout row, String type, JSONObject item, String id, int generation) {
        boolean series = type.equals("series");
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setFocusable(true);
        t.setClickable(true);
        t.setPadding(a.dp(5), a.dp(5), a.dp(5), a.dp(6));
        t.setBackground(a.bg(a.PANEL));
        t.setClipToPadding(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(a.dp(5), a.dp(6), a.dp(5), a.dp(6));
        row.addView(t, lp);

        JSONObject m = ProviderInfo.fromProvider(item, null);
        String name = m.optString("title", item.optString("name", "Untitled"));
        FrameLayout art = new FrameLayout(a);
        t.addView(art, new LinearLayout.LayoutParams(-1, a.dp(168)));
        TextView placeholder = a.label(name, 15);
        placeholder.setGravity(Gravity.CENTER);
        placeholder.setTextColor(Theme.MUTED);
        placeholder.setPadding(a.dp(6), 0, a.dp(6), 0);
        art.addView(placeholder, new FrameLayout.LayoutParams(-1, -1));
        ImageView poster = new ImageView(a);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        art.addView(poster, new FrameLayout.LayoutParams(-1, -1));
        Details.image(poster, m.optString("poster"), a.dp(140), generation, a);

        boolean fav = a.isFavorite(type, id);
        TextView label = a.label((fav ? "★ " : "") + name, 14);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPadding(a.dp(2), a.dp(5), a.dp(2), 0);
        t.addView(label, new LinearLayout.LayoutParams(-1, -2));
        String sub = series ? Watch.summary(Watch.load(a, id)) : "";
        sub = sub.isEmpty() ? m.optString("year") : "▶ " + sub;
        TextView under = a.label(sub.isEmpty() ? " " : sub, 12);
        under.setTextColor(Theme.MUTED);
        under.setSingleLine(true);
        under.setPadding(a.dp(2), 0, a.dp(2), 0);
        t.addView(under, new LinearLayout.LayoutParams(-1, -2));

        t.setTag(id);
        t.setOnClickListener(v -> a.select(item));
        // Hold OK (or Menu): add to / remove from My List without opening the details.
        t.setOnLongClickListener(v -> {
            boolean added = a.toggleMyList(type, item);
            Toast.makeText(a, (added ? "Added to My List: " : "Removed from My List: ") + name, Toast.LENGTH_SHORT).show();
            if (!added && "mylist".equals(a.category)) a.showMyList();
            return true;
        });
        return t;
    }
}
