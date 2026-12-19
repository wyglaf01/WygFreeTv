package com.wygtv.tv;

/**
 * Colour themes picked in Settings (Planet Horizon unless changed). Steampunk keeps the original brass-on-leather look and artwork;
 * the others recolour every panel, button, menu and the guide. Midnight blue, High contrast dark and Warm amber come from WygTV
 * and are tuned to be easy to read (WCAG contrast, see ThemeTest).
 * A saved theme that no longer exists (Royal blue & bronze, Blue, Cyan, Brown, Gold, Green were removed) falls back to the default.
 */
final class Theme {
    static final String[] KEYS = {"planet", "steampunk", "midnight", "contrast", "amber"};
    static final String[] LABELS = {"Planet Horizon (default)", "Steampunk (brass & leather)",
            "Midnight blue (easy to read)", "High contrast dark (easy to read)", "Warm amber (low blue light, easy to read)"};

    // Order: BG, PANEL, PANEL_END, STROKE, STROKE_FOCUS, FOCUS, ACCENT, HEADER, TEXT, MUTED, HINT, INK, TILE_A, TILE_B, TILE_STROKE, COPPER, AIRING
    private static final int[][] PALETTES = {
            {0xff031222, 0xff0A3044, 0xe6071D30, 0xff0D98BA, 0xff9FEFFF, 0xff126079, 0xff77E4F4, 0xffA1E9F5, 0xffF2FAFF, 0xffBBD4DF, 0xff97B9C9, 0xff031722, 0xffA5F4FF, 0xff31A9C1, 0xffEFFDFF, 0xffF4BC85, 0xff154A60},
            {0xff140B06, 0xff3A2414, 0xe61C100A, 0xff8A6A3A, 0xffF0C878, 0xff9C5B22, 0xffEACB86, 0xffE8B86A, 0xffF5E8CA, 0xffD9BF94, 0xffB89F7C, 0xff2A1708, 0xffF0D797, 0xffBA904A, 0xffFFF0C1, 0xffD9822B, 0xff6E3E1C},
            {0xff07102A, 0xff14244C, 0xe60C1838, 0xff9A8460, 0xffFFD466, 0xff1F3B74, 0xffFFD27A, 0xffFFE3A3, 0xffF2F5FF, 0xffCBD5EE, 0xffA8B6D8, 0xff0A1020, 0xffFFDC80, 0xffF2BC50, 0xffFFFFFF, 0xffE6A848, 0xff203C74}, // midnight navy, gold trim
            {0xff000000, 0xff161616, 0xe60C0C0C, 0xff9A8460, 0xffFFD400, 0xff0A3480, 0xffFFD84D, 0xffFFE680, 0xffF5F5F0, 0xffD6D6D0, 0xffB4B4AE, 0xff000000, 0xffFFE040, 0xffFFC400, 0xffFFFFFF, 0xffFFB000, 0xff2E2E2E}, // high contrast: black, off-white text, yellow focus edge
            {0xff181008, 0xff2E2112, 0xe622180C, 0xffA07840, 0xffFFBE48, 0xff4C3214, 0xffFFC468, 0xffFFD892, 0xffFFEBC8, 0xffF2D29E, 0xffD6B484, 0xff1A1006, 0xffFFD488, 0xffF5AE48, 0xffFFF3D6, 0xffE89438, 0xff47321A}, // warm amber: no blue light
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
