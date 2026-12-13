package com.wygtv.tv;

import android.app.AlertDialog;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class FreeTvPicker {
    private final MainActivity activity;
    private final Runnable afterSave;
    private final List<FreeTvCatalog.Source> countries = new ArrayList<>();
    private final List<FreeTvCatalog.Source> languages = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();

    private FreeTvPicker(MainActivity activity, List<FreeTvCatalog.Source> sources, Runnable afterSave) {
        this.activity = activity;
        this.afterSave = afterSave;
        for (FreeTvCatalog.Source source : sources) {
            (source.path.startsWith("countries/") ? countries : languages).add(source);
        }
    }

    static void open(MainActivity activity, Runnable afterSave) {
        new Dialogs.Builder(activity).setTitle("Free Internet TV")
                .setItems(new String[]{"U.S. Free TV (IPTV-org) — Save & load", "Worldwide Free TV (IPTV-org) — Save & load", "Nexonic Verified TV — Save & load", "Browse countries and languages", "Free TV providers (official websites)"}, (d, which) -> {
                    if (which == 0) quickAdd(activity, afterSave, "U.S. Free TV", "https://iptv-org.github.io/iptv/countries/us.m3u");
                    else if (which == 1) quickAdd(activity, afterSave, "Worldwide Free TV", "https://iptv-org.github.io/iptv/index.m3u");
                    else if (which == 2) quickAdd(activity, afterSave, "Nexonic Verified TV", "https://nexonic-technologies.github.io/nexonic-iptv/playlists/verified.m3u");
                    else if (which == 3) loadCatalog(activity, afterSave); else showProviders(activity, afterSave);
                }).setNegativeButton("Cancel", null).show();
    }

    private static void quickAdd(MainActivity activity, Runnable afterSave, String title, String url) {
        Library library = activity.library;
        JSONArray all = library.all();
        JSONObject playlist = null;
        for (int i = 0; i < all.length(); i++) {
            JSONObject item = all.optJSONObject(i);
            if (item != null && Library.M3U.equals(item.optString("type"))
                    && url.equals(item.optString("url").trim())) {
                playlist = item;
                break;
            }
        }
        if (playlist == null) {
            playlist = Library.newPlaylist(Library.M3U);
            try {
                playlist.put("title", title).put("url", url);
            } catch (JSONException e) {
                Menus.alert(activity, "Couldn’t save the free TV playlist.");
                return;
            }
            all.put(playlist);
            library.saveAll(all);
        }
        activity.switchPlaylist(playlist);
        afterSave.run();
    }

    private static void showProviders(MainActivity activity, Runnable afterSave) {
        String[] names = {"Plex Live TV", "Nexonic IPTV", "Pluto TV", "Samsung TV Plus", "Roku Channel", "Xumo Play", "Sling Freestream", "Tubi", "LG Channels", "DistroTV", "Local Now", "Zeam", "STIRR", "ViX"};
        String[] urls = {"https://www.plex.tv/watch-free/", "https://github.com/nexonic-technologies/nexonic-iptv", "https://pluto.tv/", "https://www.samsungtvplus.com/", "https://therokuchannel.roku.com/", "https://play.xumo.com/", "https://www.sling.com/freestream", "https://tubitv.com/", "https://www.lgchannels.com/", "https://www.distro.tv/", "https://localnow.com/", "https://zeam.com/", "https://stirr.com/", "https://vix.com/"};
        new Dialogs.Builder(activity).setTitle("Free TV providers • external websites")
                .setItems(names, (d, which) -> {
                    try {
                        activity.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(urls[which])));
                    } catch (android.content.ActivityNotFoundException e) {
                        new Dialogs.Builder(activity).setTitle(names[which]).setMessage("Open this address on a device with a web browser:\n" + urls[which]).setPositiveButton("OK", null).show();
                    }
                }).setNegativeButton("Back", (d, which) -> open(activity, afterSave)).show();
    }

    private static void loadCatalog(MainActivity activity, Runnable afterSave) {
        int screen = activity.screenGeneration;
        AlertDialog loading = new Dialogs.Builder(activity).setTitle("Free TV playlists")
                .setMessage("Loading countries and languages from iptv-org…")
                .setNegativeButton("Cancel", null).show();
        new Thread(() -> {
            List<FreeTvCatalog.Source> sources;
            try {
                sources = FreeTvCatalog.parse(Library.download(FreeTvCatalog.INDEX, 12000));
            } catch (Exception e) {
                sources = java.util.Collections.emptyList();
            }
            List<FreeTvCatalog.Source> catalog = sources;
            activity.runOnUiThread(() -> {
                if (!loading.isShowing()) return;
                loading.dismiss();
                if (activity.isFinishing() || activity.isDestroyed() || screen != activity.screenGeneration) return;
                if (catalog.isEmpty()) {
                    new Dialogs.Builder(activity).setTitle("Couldn’t load Free TV playlists")
                            .setMessage("Check your connection and try again. Your saved playlists are still available.")
                            .setPositiveButton("Retry", (dialog, which) -> loadCatalog(activity, afterSave))
                            .setNegativeButton("Back", null).show();
                    return;
                }
                new FreeTvPicker(activity, catalog, afterSave).show();
            });
        }, "FreeTV-Catalog").start();
    }

    private int count(List<FreeTvCatalog.Source> choices) {
        int count = 0;
        for (FreeTvCatalog.Source source : choices) if (selected.contains(source.path)) count++;
        return count;
    }

    private void show() {
        String[] rows = {"Countries  •  " + count(countries) + " selected",
                "Languages  •  " + count(languages) + " selected"};
        Dialogs.Builder dialog = new Dialogs.Builder(activity);
        dialog.setTitle("Choose Free TV playlists");
        dialog.setItems(rows, (d, which) -> {
            if (which == 0) choose("Countries", countries);
            else choose("Languages", languages);
        });
        if (!selected.isEmpty()) dialog.setPositiveButton("Save " + selected.size(), (d, which) -> save());
        dialog.setNegativeButton("Cancel", null).show();
    }

    private void choose(String title, List<FreeTvCatalog.Source> choices) {
        Set<String> saved = savedSources(activity.library.all());
        String[] labels = new String[choices.size()];
        boolean[] checked = new boolean[choices.size()];
        for (int i = 0; i < choices.size(); i++) {
            FreeTvCatalog.Source source = choices.get(i);
            labels[i] = source.name + (saved.contains(source.path) ? "  •  Saved" : "");
            checked[i] = selected.contains(source.path);
        }
        new Dialogs.Builder(activity).setTitle(title)
                .setMultiChoiceItems(labels, checked, (d, which, on) -> checked[which] = on)
                .setPositiveButton("Done", (d, which) -> {
                    for (int i = 0; i < choices.size(); i++) {
                        String path = choices.get(i).path;
                        if (checked[i]) selected.add(path); else selected.remove(path);
                    }
                    show();
                })
                .setNegativeButton("Back", (d, which) -> show()).setOnCancelListener(d -> show()).show();
    }

    private void save() {
        Library library = activity.library;
        JSONArray all = library.all();
        Set<String> saved = savedSources(all);
        List<FreeTvCatalog.Source> choices = new ArrayList<>(countries);
        choices.addAll(languages);
        JSONObject first = null;
        for (FreeTvCatalog.Source source : choices) {
            if (!selected.contains(source.path) || !saved.add(source.path)) continue;
            JSONObject playlist = Library.newPlaylist(Library.M3U);
            try {
                playlist.put("title", source.title()).put("url", source.url());
            } catch (JSONException e) {
                Menus.alert(activity, "Couldn’t save the selected playlists.");
                return;
            }
            if (first == null) first = playlist;
            all.put(playlist);
        }
        if (first != null) {
            library.saveAll(all);
            if (library.activeId().isEmpty()) activity.switchPlaylist(first);
        }
        Toast.makeText(activity, first == null ? "Selected playlists are already saved."
                : "Free TV playlists saved.", Toast.LENGTH_LONG).show();
        afterSave.run();
    }

    private static Set<String> savedSources(JSONArray all) {
        Set<String> paths = new HashSet<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject playlist = all.optJSONObject(i);
            if (playlist == null || !Library.M3U.equals(playlist.optString("type"))) continue;
            String path = FreeTvCatalog.pathOf(playlist.optString("url"));
            if (!path.isEmpty()) paths.add(path);
        }
        return paths;
    }
}
