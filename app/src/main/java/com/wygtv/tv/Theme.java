package com.wygtv.tv;

/**
 * Colour themes picked in Settings (Planet Horizon unless changed). Steampunk keeps the original brass-on-leather look and artwork;
 * Planet Horizon recolours every panel, button, menu and the guide, and washes the artwork in its own colour.
 * A saved theme that no longer exists (Royal blue & bronze, Blue, Cyan, Brown, Gold, Green were removed) falls back to the default.
 */
final class Theme {
    static final String[] KEYS = {"planet", "steampunk"};
    static final String[] LABELS = {"Planet Horizon (default)", "Steampunk (brass & leather)"};

    // Order: BG, PANEL, PANEL_END, STROKE, STROKE_FOCUS, FOCUS, ACCENT, HEADER, TEXT, MUTED, HINT, INK, TILE_A, TILE_B, TILE_STROKE, COPPER, AIRING
    private static final int[][] PALETTES = {
            {0xff031222, 0xff0A3044, 0xe6071D30, 0xff0D98BA, 0xff9FEFFF, 0xff126079, 0xff77E4F4, 0xffA1E9F5, 0xffF2FAFF, 0xffBBD4DF, 0xff97B9C9, 0xff031722, 0xffA5F4FF, 0xff31A9C1, 0xffEFFDFF, 0xffF4BC85, 0xff154A60},
            {0xff140B06, 0xff3A2414, 0xe61C100A, 0xff8A6A3A, 0xffF0C878, 0xff9C5B22, 0xffEACB86, 0xffE8B86A, 0xffF5E8CA, 0xffD9BF94, 0xffB89F7C, 0xff2A1708, 0xffF0D797, 0xffBA904A, 0xffFFF0C1, 0xffD9822B, 0xff6E3E1C},
    };

    /** Used when no theme has been picked in Settings. */
    static final String DEFAULT = "planet";
    static String key = DEFAULT;
    static int BG, PANEL, PANEL_END, STROKE, STROKE_FOCUS, FOCUS, ACCENT, HEADER, TEXT, MUTED, HINT, INK, TILE_A, TILE_B, TILE_STROKE, COPPER, AIRING;

    static { apply(DEFAULT); }

    private Theme() { }

    static void apply(String k) {
        int i = indexOf(k);
        key = KEYS[i];
        int[] p = PALETTES[i];
        BG = p[0]; PANEL = p[1]; PANEL_END = p[2]; STROKE = p[3]; STROKE_FOCUS = p[4]; FOCUS = p[5]; ACCENT = p[6]; HEADER = p[7];
        TEXT = p[8]; MUTED = p[9]; HINT = p[10]; INK = p[11]; TILE_A = p[12]; TILE_B = p[13]; TILE_STROKE = p[14]; COPPER = p[15]; AIRING = p[16];
    }

    static int indexOf(String k) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(k)) return i;
        return 0;
    }

    static boolean steampunk() { return key.equals("steampunk"); }

    /** The colour with its alpha replaced. */
    static int alpha(int color, int a) { return (color & 0x00ffffff) | (a << 24); }

    /** A mix of two colours, t = 0 gives a, t = 1 gives b (alpha mixed too). */
    static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s <= 24; s += 8) {
            int ca = (a >>> s) & 0xff, cb = (b >>> s) & 0xff;
            r |= (Math.round(ca + (cb - ca) * t) & 0xff) << s;
        }
        return r;
    }
}
