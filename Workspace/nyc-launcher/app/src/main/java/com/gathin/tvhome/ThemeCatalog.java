package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Personal offline library. Existing external theme tools continue to write the original root. */
final class ThemeCatalog {
    private ThemeCatalog() {}
    private static final String[] IDS = {"NYC-After-Dark", "aerial", "cinematic", "default", "dock-glass", "glass", "minimal", "nature-calm"};
    private static final String[] LABELS = {"NYC After Dark", "Aerial", "Cinematic", "Default", "Dock Glass", "Glass", "Minimal", "Nature Calm"};
    static boolean allowed(String name) {
        for (String id : IDS) if (id.equals(name)) return true;
        return false;
    }
    static String activeName(Context context) {
        File root = context.getExternalFilesDir(null);
        if (root == null) return "";
        File selection = new File(root, "selected-theme.txt");
        if (!selection.isFile() || selection.length() > 64) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(selection), StandardCharsets.UTF_8))) {
            String name = reader.readLine();
            return name != null && allowed(name.trim()) ? name.trim() : "";
        } catch (IOException ignored) { return ""; }
    }
    static File directory(Context context) {
        File root = context.getExternalFilesDir(null);
        if (root == null) return null;
        String name = activeName(context);
        if (name.isEmpty()) return root;
        File profile = new File(new File(root, "theme-library"), name);
        return new File(profile, "config.json").isFile() ? profile : root;
    }
    static void show(Activity activity) {
        String active = activeName(activity);
        int selected = -1;
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(active)) selected = i;
        new AlertDialog.Builder(activity).setTitle("Themes")
            .setSingleChoiceItems(LABELS, selected, (dialog, index) -> {
                try {
                    select(activity, IDS[index]);
                    dialog.dismiss();
                    activity.finish();
                } catch (IOException error) {
                    Toast.makeText(activity, "Theme could not be loaded. Your current theme is unchanged.", Toast.LENGTH_LONG).show();
                }
            }).setNegativeButton(android.R.string.cancel, null).show();
    }
    private static void select(Context context, String name) throws IOException {
        if (!allowed(name)) throw new IOException("Unknown theme");
        File root = context.getExternalFilesDir(null);
        if (root == null) throw new IOException("Storage unavailable");
        if (!name.isEmpty()) {
            File config = new File(new File(new File(root, "theme-library"), name), "config.json");
            if (!config.isFile()) throw new IOException("Theme missing");
            try (FileInputStream input = new FileInputStream(config)) {
                byte[] data = new byte[(int) config.length()];
                new DataInputStream(input).readFully(data);
                new org.json.JSONObject(new String(data, StandardCharsets.UTF_8));
            } catch (org.json.JSONException error) { throw new IOException(error); }
        }
        File temp = new File(root, "selected-theme.tmp");
        try (FileOutputStream stream = new FileOutputStream(temp)) {
            stream.write((name + "\n").getBytes(StandardCharsets.UTF_8));
            stream.getFD().sync();
        }
        if (!temp.renameTo(new File(root, "selected-theme.txt"))) throw new IOException("Cannot save selection");
        SharedPreferences prefs = context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
        prefs.edit().remove("columns").remove(Config.ROWS_BELOW_DOCK_KEY).remove("animations")
            .remove("advanced_effects").remove(Config.WALLPAPER_CHOICE_KEY)
            .remove(Config.DOCK_OPACITY_KEY).remove(Config.CLOCK_FORMAT_KEY)
            .putLong(Config.SETTINGS_REVISION_KEY, prefs.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).commit();
    }
}
