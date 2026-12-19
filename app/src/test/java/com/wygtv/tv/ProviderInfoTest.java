package com.wygtv.tv;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class ProviderInfoTest {
    private static void clean(String raw, String title, String year) {
        String[] c = ProviderInfo.cleanTitle(raw);
        assertEquals(raw, title, c[0]);
        assertEquals(raw, year, c[1]);
    }

    @Test public void cleansProviderTitles() {
        clean("EN - The Batman (2022) 4K", "The Batman", "2022");
        clean("|EN| Dune: Part Two [2024] FHD", "Dune: Part Two", "2024");
        clean("[4K] Oppenheimer - 2023", "Oppenheimer", "2023");
        clean("Blade Runner 2049 (2017)", "Blade Runner 2049", "2017");
        clean("1917", "1917", "");
        clean("Breaking Bad", "Breaking Bad", "");
        clean("FR: Amélie (2001) MULTI", "Amélie", "2001");
        clean("The.Matrix.1999.1080p", "The Matrix", "1999");
    }

    @Test public void providerInfoGivesTitleYearAndPosterOnly() throws Exception {
        JSONObject item = new JSONObject().put("name", "EN - Heat (1995)").put("stream_icon", "http://img/heat.jpg").put("rating", "8");
        JSONObject answer = new JSONObject().put("info", new JSONObject()
                .put("plot", "A cop and a thief.").put("cast", "Al Pacino, Robert De Niro").put("director", "Michael Mann")
                .put("genre", "Crime").put("releasedate", "1995-12-15").put("rating", "8.3"));
        JSONObject m = ProviderInfo.fromProvider(item, answer);
        assertEquals("Heat", m.getString("title"));
        assertEquals("1995", m.getString("year"));
        assertEquals("http://img/heat.jpg", m.getString("poster"));
        assertFalse(m.has("plot"));
        assertFalse(m.has("cast"));
        assertFalse(m.has("rating"));
    }

    @Test public void emptyProviderInfoStillHasTitleAndYear() throws Exception {
        JSONObject m = ProviderInfo.fromProvider(new JSONObject().put("name", "Up (2009)"), new JSONObject().put("info", new JSONArray()));
        assertEquals("Up", m.getString("title"));
        assertEquals("2009", m.getString("year"));
    }
}
