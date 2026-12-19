package com.wygtv.tv;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The title, year and poster of a movie or series, from its list item and (when fetched) the provider's
 * get_vod_info / get_series_info answer. Turned into a flat "meta" object: title, year, poster.
 */
final class ProviderInfo {
    private ProviderInfo() { }

    // ------------------------------------------------------------------ titles

    private static final Pattern LEAD_TAGS = Pattern.compile("^\\s*(?:[\\[|(][^\\]|)]{1,12}[\\]|)]\\s*[-:|]?\\s*)+");
    private static final Pattern LEAD_LANG = Pattern.compile("^\\s*[A-Z]{2,3}(?:[-/][A-Z0-9]{2,3})?\\s*[-:|]\\s+");
    private static final Pattern YEAR_BRACKETS = Pattern.compile("[(\\[]\\s*((?:19|20)\\d\\d)\\s*[)\\]]");
    private static final Pattern YEAR_TAIL = Pattern.compile("(?:\\s+-\\s*|\\s+)((?:19|20)\\d\\d)\\s*$");
    private static final Pattern BRACKETS = Pattern.compile("[(\\[][^)\\]]*[)\\]]");
    private static final Pattern QUALITY = Pattern.compile("(?i)(?<![\\p{L}\\d])(?:4k|8k|uhd|fhd|hd|sd|hdr10?|hdr|dv|hevc|h\\.?26[45]|x26[45]|2160p|1080p|720p|480p|multi|multisub|vostfr|vost|dual|dubbed|subbed|imax)(?![\\p{L}\\d])");

    /** "EN - The Batman (2022) 4K" → {"The Batman", "2022"}. The year is "" when the name has none. */
    static String[] cleanTitle(String raw) {
        String s = raw == null ? "" : raw.replace('_', ' ').replace('.', ' ').trim();
        s = LEAD_TAGS.matcher(s).replaceFirst("");
        s = LEAD_LANG.matcher(s).replaceFirst("");
        String year = "";
        Matcher m = YEAR_BRACKETS.matcher(s);
        if (m.find()) { year = m.group(1); s = s.substring(0, m.start()) + " " + s.substring(m.end()); }
        s = BRACKETS.matcher(s).replaceAll(" ");
        s = QUALITY.matcher(s).replaceAll(" ");
        s = s.replaceAll("\\s+", " ").trim();
        if (year.isEmpty()) {
            m = YEAR_TAIL.matcher(s);
            if (m.find() && m.start() > 0) { year = m.group(1); s = s.substring(0, m.start()); }
        }
        s = s.replaceAll("^[\\s\\-:|•]+|[\\s\\-:|•]+$", "").trim();
        if (s.isEmpty()) s = raw == null ? "" : raw.trim();
        return new String[]{s, year};
    }

    // ------------------------------------------------------------------ provider (Xtream) info

    /** The meta object from a list item plus the provider's get_vod_info / get_series_info answer (may be null). */
    static JSONObject fromProvider(JSONObject item, JSONObject answer) {
        JSONObject info = answer == null ? null : answer.optJSONObject("info");
        if (info == null) info = new JSONObject();
        if (item == null) item = new JSONObject();
        JSONObject meta = new JSONObject();
        String[] clean = cleanTitle(item.optString("name", info.optString("name")));
        put(meta, "title", clean[0]);
        String year = first(info, "releasedate", "releaseDate", "release_date", "year");
        if (year.isEmpty()) year = item.optString("year", "");
        year = yearOf(year);
        put(meta, "year", year.isEmpty() ? clean[1] : year);
        put(meta, "poster", url(first(info, "movie_image", "cover_big", "cover")));
        if (meta.optString("poster").isEmpty()) put(meta, "poster", url(first(item, "stream_icon", "cover")));
        return meta;
    }

    // ------------------------------------------------------------------ helpers

    private static void put(JSONObject o, String k, String v) {
        if (v == null) return;
        v = v.trim();
        if (v.isEmpty() || v.equals("null") || v.equals("[]")) return;
        try { o.put(k, v); } catch (Exception ignored) { }
    }

    private static String first(JSONObject o, String... keys) {
        for (String k : keys) {
            Object v = o.opt(k);
            String s = v instanceof JSONArray ? firstOf(v) : v == null ? "" : String.valueOf(v).trim();
            if (!s.isEmpty() && !s.equals("null") && !s.equals("0")) return s;
        }
        return "";
    }

    private static String firstOf(Object v) {
        if (v instanceof JSONArray) {
            JSONArray a = (JSONArray) v;
            for (int i = 0; i < a.length(); i++) { String s = a.optString(i, "").trim(); if (!s.isEmpty()) return s; }
            return "";
        }
        return v == null ? "" : String.valueOf(v).trim();
    }

    static String yearOf(String date) {
        Matcher m = Pattern.compile("(?:19|20)\\d\\d").matcher(date == null ? "" : date);
        return m.find() ? m.group() : "";
    }

    private static String url(String s) { return s != null && (s.startsWith("http://") || s.startsWith("https://")) ? s : ""; }
}
