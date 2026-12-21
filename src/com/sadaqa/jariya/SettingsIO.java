package com.sadaqa.jariya;

import android.content.*;
import android.util.Base64;
import org.json.*;
import java.io.*;
import java.util.*;

/** Export/import of every setting the app keeps: web settings (localStorage), shared prefs, widget images, custom audio. */
public class SettingsIO {
    static final int SCHEMA = 1;
    static final long MAX_FILE = 4L * 1024 * 1024;
    static final long MAX_TOTAL = 8L * 1024 * 1024;
    static final String[] FILES = {"widget_bg.png", "widget_bgL.png", "widget_bgT.png", "adhan_custom", "dua_custom"};

    static byte[] readAll(File f) throws IOException {
        InputStream in = new FileInputStream(f);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[65536]; int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return bo.toByteArray();
    }

    static String versionName(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Throwable t) { return ""; }
    }

    static String build(Context c, String localJson) throws Exception {
        JSONObject doc = new JSONObject();
        doc.put("app", "huda");
        doc.put("schema", SCHEMA);
        doc.put("appVersion", versionName(c));
        doc.put("exportedAt", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date()));
        doc.put("local", new JSONObject(localJson == null || localJson.trim().length() == 0 ? "{}" : localJson));
        SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
        JSONObject prefs = new JSONObject();
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            Object v = e.getValue();
            if (v == null) continue;
            if (v instanceof Set) {
                JSONArray a = new JSONArray();
                for (Object o : (Set<?>) v) a.put(String.valueOf(o));
                prefs.put(e.getKey(), a);
            } else prefs.put(e.getKey(), v);
        }
        doc.put("prefs", prefs);
        JSONObject files = new JSONObject();
        JSONArray skipped = new JSONArray();
        long total = 0;
        for (String n : FILES) {
            File f = new File(c.getFilesDir(), n);
            if (!f.exists() || f.length() == 0) continue;
            if (f.length() > MAX_FILE || total + f.length() > MAX_TOTAL) { skipped.put(n); continue; }
            files.put(n, Base64.encodeToString(readAll(f), Base64.NO_WRAP));
            total += f.length();
        }
        doc.put("files", files);
        doc.put("skipped", skipped);
        return doc.toString();
    }

    /** Throws IllegalArgumentException with a code the UI turns into a plain Arabic message. */
    static JSONObject parse(String text) throws Exception {
        if (text == null || text.trim().length() == 0) throw new IllegalArgumentException("empty");
        JSONObject d;
        try { d = new JSONObject(text); } catch (Exception e) { throw new IllegalArgumentException("shape"); }
        if (!"huda".equals(d.optString("app", ""))) throw new IllegalArgumentException("app");
        if (!d.has("schema")) throw new IllegalArgumentException("shape");
        int sc = d.optInt("schema", 0);
        if (sc < 1) throw new IllegalArgumentException("shape");
        if (sc > SCHEMA) throw new IllegalArgumentException("newer");
        if (!(d.opt("local") instanceof JSONObject)) throw new IllegalArgumentException("shape");
        if (!(d.opt("prefs") instanceof JSONObject)) throw new IllegalArgumentException("shape");
        return d;
    }

    static JSONObject summary(Context c, JSONObject d) {
        JSONObject s = new JSONObject();
        try {
            s.put("appVersion", d.optString("appVersion", ""));
            s.put("exportedAt", d.optString("exportedAt", ""));
            s.put("schema", d.optInt("schema", 1));
            JSONObject local = d.optJSONObject("local");
            JSONObject prefs = d.optJSONObject("prefs");
            JSONObject files = d.optJSONObject("files");
            int n = 0;
            if (local != null) n += local.length();
            if (prefs != null) n += prefs.length();
            s.put("settings", n);
            s.put("hasWidget", files != null && (files.has("widget_bg.png") || files.has("widget_bgL.png") || files.has("widget_bgT.png")));
            s.put("hasAudio", files != null && (files.has("adhan_custom") || files.has("dua_custom")));
            JSONObject l = local == null ? null : local.optJSONObject("loc");
            s.put("place", l == null ? "" : l.optString("name", ""));
            s.put("method", local == null ? "" : local.optString("method", ""));
            s.put("sound", local == null ? "" : local.optString("sound", ""));
            s.put("appName", local == null ? "" : local.optString("name", ""));
            JSONArray sk = d.optJSONArray("skipped");
            s.put("skipped", sk == null ? new JSONArray() : sk);
        } catch (Exception e) { }
        return s;
    }

    static void apply(Context c, JSONObject d) throws Exception {
        SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
        JSONObject prefs = d.getJSONObject("prefs");
        SharedPreferences.Editor ed = p.edit();
        ed.clear();
        for (Iterator<String> it = prefs.keys(); it.hasNext(); ) {
            String k = it.next();
            Object v = prefs.opt(k);
            if (v instanceof String) ed.putString(k, (String) v);
            else if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
            else if (v instanceof Integer) ed.putInt(k, (Integer) v);
            else if (v instanceof Long) ed.putLong(k, (Long) v);
            else if (v instanceof Double) ed.putFloat(k, ((Double) v).floatValue());
            else if (v instanceof JSONArray) {
                JSONArray a = (JSONArray) v;
                Set<String> set = new HashSet<String>();
                for (int i = 0; i < a.length(); i++) set.add(a.optString(i, ""));
                ed.putStringSet(k, set);
            }
        }
        ed.commit();
        JSONObject files = d.optJSONObject("files");
        if (files != null) {
            List<String> ok = Arrays.asList(FILES);
            for (Iterator<String> it = files.keys(); it.hasNext(); ) {
                String n = it.next();
                if (!ok.contains(n)) continue;
                byte[] b = Base64.decode(files.getString(n), Base64.DEFAULT);
                FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), n));
                o.write(b); o.close();
            }
        }
        // if the file chose a custom sound but that sound did not travel, fall back instead of going silent
        JSONObject local = d.optJSONObject("local");
        boolean wantsCustom = "custom".equals(p.getString("asound", "")) || (local != null && "custom".equals(local.optString("sound", "")));
        if (wantsCustom && new File(c.getFilesDir(), "adhan_custom").length() == 0) {
            p.edit().putString("asound", "adhan").apply();
        }
        Scheduler.scheduleAll(c);
        WidgetUpdater.updateAll(c, null);
    }
}
