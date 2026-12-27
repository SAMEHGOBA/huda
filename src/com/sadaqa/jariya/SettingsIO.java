package com.sadaqa.jariya;

import android.content.*;
import org.json.*;
import java.io.*;
import java.util.*;

/**
 * The settings file: the user's own choices, by name, and nothing else.
 *
 * Export writes only the keys in SettingsPolicy. Import applies only those keys, counts what it
 * refused, and never clears anything: a key that is not in the file stays as it is on the phone,
 * and a file that carries nothing we know leaves the settings untouched.
 */
public class SettingsIO {
    static final int SCHEMA = 2;
    static final long MAX_FILE = 4L * 1024 * 1024;

    static String versionName(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Throwable t) { return ""; }
    }

    static String build(Context c, String localJson) throws Exception {
        JSONObject doc = new JSONObject();
        doc.put("app", "huda");
        doc.put("schema", SCHEMA);
        doc.put("appVersion", versionName(c));
        doc.put("exportedAt", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date()));

        JSONObject localIn;
        try { localIn = new JSONObject(localJson == null || localJson.trim().length() == 0 ? "{}" : localJson); }
        catch (Exception e) { localIn = new JSONObject(); }
        JSONObject localOut = new JSONObject();
        int refusedLocal = 0;
        for (Iterator<String> it = localIn.keys(); it.hasNext(); ) {
            String k = it.next();
            Object v = localIn.opt(k);
            if (SettingsPolicy.allowsLocal(k) && SettingsPolicy.valueOk(v)) localOut.put(k, v);
            else refusedLocal++;
        }
        doc.put("local", localOut);

        JSONObject prefsOut = new JSONObject();
        int refusedPrefs = 0;
        SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            if (v == null) continue;
            if (SettingsPolicy.allowsPref(k) && SettingsPolicy.valueOk(v)) {
                if (v instanceof Set) {
                    JSONArray a = new JSONArray();
                    for (Object o : (Set<?>) v) a.put(String.valueOf(o));
                    prefsOut.put(k, a);
                } else prefsOut.put(k, v);
            } else refusedPrefs++;
        }
        doc.put("prefs", prefsOut);
        doc.put("refused", refusedLocal + refusedPrefs);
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
        if (!SettingsPolicy.usable(toMap(d.optJSONObject("local")), toMap(d.optJSONObject("prefs"))))
            throw new IllegalArgumentException("nothing");
        return d;
    }

    static Map<String, Object> toMap(JSONObject o) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        if (o == null) return m;
        for (Iterator<String> it = o.keys(); it.hasNext(); ) {
            String k = it.next();
            m.put(k, o.opt(k));
        }
        return m;
    }

    static JSONObject summary(Context c, JSONObject d) {
        JSONObject s = new JSONObject();
        try {
            s.put("appVersion", d.optString("appVersion", ""));
            s.put("exportedAt", d.optString("exportedAt", ""));
            s.put("schema", d.optInt("schema", 1));
            Map<String, Object> lm = toMap(d.optJSONObject("local"));
            Map<String, Object> pm = toMap(d.optJSONObject("prefs"));
            int[] l = SettingsPolicy.count(lm, true);
            int[] p = SettingsPolicy.count(pm, false);
            s.put("settings", l[0] + p[0]);
            s.put("applied", l[0] + p[0]);
            s.put("refused", l[1] + p[1]);
            JSONObject loc = d.optJSONObject("local");
            JSONObject place = loc == null ? null : loc.optJSONObject("loc");
            s.put("place", place == null ? "" : place.optString("name", ""));
            s.put("method", loc == null ? "" : loc.optString("method", ""));
            s.put("sound", loc == null ? "" : loc.optString("sound", ""));
            s.put("appName", loc == null ? "" : loc.optString("name", ""));
            s.put("hasWidget", false);
            s.put("hasAudio", false);
            s.put("skipped", new JSONArray());
        } catch (Exception e) { }
        return s;
    }

    /** Applies only allow-listed keys. Nothing is cleared first: what the file lacks stays as it is. */
    static int apply(Context c, JSONObject d) throws Exception {
        Map<String, Object> prefsPlan = SettingsPolicy.plan(toMap(d.optJSONObject("prefs")), false);
        SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
        SharedPreferences.Editor ed = p.edit();
        for (Map.Entry<String, Object> e : prefsPlan.entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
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

        Map<String, Object> localPlan = SettingsPolicy.plan(toMap(d.optJSONObject("local")), true);
        // if the file chose a custom sound but that sound does not travel, fall back to the bundled one
        if ("custom".equals(String.valueOf(localPlan.get("sound"))) || "custom".equals(p.getString("asound", ""))) {
            if (new File(c.getFilesDir(), "adhan_custom").length() == 0) {
                localPlan.remove("sound");
                p.edit().putString("asound", "adhan").apply();
            }
        }
        Scheduler.scheduleAll(c);
        WidgetUpdater.updateAll(c, null);
        return localPlan.size() + prefsPlan.size();
    }
}
