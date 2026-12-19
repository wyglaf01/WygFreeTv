package com.wygtv.tv;

import org.junit.Test;
import static org.junit.Assert.*;

public class ThemeTest {
    @Test public void everyThemeHasAPaletteAndUnknownFallsBackToPlanetHorizon() {
        for (String k : Theme.KEYS) { Theme.apply(k); assertEquals(k, Theme.key); assertNotEquals(0, Theme.PANEL); }
        Theme.apply("nonsense");
        assertEquals("planet", Theme.key);
        assertEquals(Theme.DEFAULT, Theme.KEYS[0]);
        assertFalse(Theme.steampunk());
        assertEquals(Theme.KEYS.length, Theme.LABELS.length);
    }
    @Test public void removedThemesFallBackToPlanetHorizon() {
        for (String k : new String[]{"royal", "blue", "cyan", "brown", "gold", "green"}) {
            Theme.apply(k);
            assertEquals("planet", Theme.key);
        }
        for (String gone : new String[]{"royal", "blue", "cyan", "brown", "gold", "green"}) for (String k : Theme.KEYS) assertNotEquals(gone, k);
    }
    @Test public void alphaAndMix() {
        assertEquals(0x80123456, Theme.alpha(0xff123456, 0x80));
        assertEquals(0xff000000, Theme.mix(0xff000000, 0xffffffff, 0f));
        assertEquals(0xff808080, Theme.mix(0xff000000, 0xffffffff, 0.5f));
    }
    /** WCAG relative luminance contrast ratio of two colours. */
    private static double contrast(int a, int b) {
        double la = lum(a), lb = lum(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }
    private static double lum(int c) {
        double[] v = new double[3];
        for (int i = 0; i < 3; i++) { double x = ((c >> (16 - 8 * i)) & 0xff) / 255.0; v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4); }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }
    @Test public void easyToReadThemesMeetContrast() {
        for (String k : new String[]{"midnight", "contrast", "amber"}) {
            Theme.apply(k);
            assertEquals(k, Theme.key);
            // Main text 7:1 (WCAG AAA) on panels, the screen, airing rows and focused rows.
            for (int bg : new int[]{Theme.PANEL, Theme.BG, Theme.AIRING, Theme.FOCUS}) assertTrue(k, contrast(Theme.TEXT, bg) >= 7);
            assertTrue(k, contrast(Theme.INK, Theme.TILE_A) >= 7 && contrast(Theme.INK, Theme.TILE_B) >= 7);
            // Secondary, hint, accent and heading text: at least AA (4.5:1) on panels.
            for (int fg : new int[]{Theme.MUTED, Theme.HINT, Theme.ACCENT, Theme.HEADER}) assertTrue(k, contrast(fg, Theme.PANEL) >= 4.5);
            // The focus edge stands out from the screen, panels and focused fill (3:1).
            for (int bg : new int[]{Theme.BG, Theme.PANEL, Theme.FOCUS}) assertTrue(k, contrast(Theme.STROKE_FOCUS, bg) >= 3);
        }
        Theme.apply(Theme.DEFAULT);
    }
}
