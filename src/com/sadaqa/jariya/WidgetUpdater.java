package com.sadaqa.jariya;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.*;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.net.Uri;
import android.widget.RemoteViews;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class WidgetUpdater {
    static String ar(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) b.append(ch >= '0' && ch <= '9' ? (char) ('\u0660' + (ch - '0')) : ch);
        return b.toString();
    }

    static String fmt(long t, boolean h24) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
        String mm = (m < 10 ? "0" : "") + m;
        if (h24) return ar((h < 10 ? "0" : "") + h + ":" + mm);
        return ar((h % 12 == 0 ? 12 : h % 12) + ":" + mm) + (h >= 12 ? " م" : " ص");
    }

    static String desc(int c) {
        if (c == 0) return "صافٍ";
        if (c == 1 || c == 2) return "غائم جزئيًا";
        if (c == 3) return "غائم";
        if (c == 45 || c == 48) return "ضباب";
        if (c >= 51 && c <= 57) return "رذاذ";
        if ((c >= 61 && c <= 67) || (c >= 80 && c <= 82)) return "مطر";
        if ((c >= 71 && c <= 77) || c == 85 || c == 86) return "ثلج";
        if (c == 95) return "عاصفة رعدية";
        if (c == 96 || c == 99) return "عاصفة رعدية وبرد";
        return "";
    }

    static void updateAll(final Context c, final BroadcastReceiver.PendingResult pr) {
        final Context app = c.getApplicationContext();
        try { render(app); } catch (Exception e) { }
        try { WidgetProvider.scheduleTick(app); } catch (Throwable t) { }
        final SharedPreferences p = app.getSharedPreferences(Scheduler.PREFS, 0);
        boolean has = p.contains("wlat");
        boolean stale = true;
        try {
            JSONObject w = new JSONObject(p.getString("wx", "{}"));
            double la = Double.parseDouble(p.getString("wlat", "0")), lo = Double.parseDouble(p.getString("wlon", "0"));
            stale = !(System.currentTimeMillis() - w.optLong("t", 0) < 30 * 60000L
                    && Math.abs(w.optDouble("lat", 99) - la) < 0.1 && Math.abs(w.optDouble("lon", 99) - lo) < 0.1);
        } catch (Exception e) { }
        if (!has || !stale) { if (pr != null) pr.finish(); return; }
        new Thread(new Runnable() { public void run() {
            try { fetch(app); render(app); } catch (Exception e) { }
            if (pr != null) pr.finish();
        }}).start();
    }

    static void fetch(Context c) throws Exception {
        SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
        String la = p.getString("wlat", "0"), lo = p.getString("wlon", "0");
        URL u = new URL("https://api.open-meteo.com/v1/forecast?latitude=" + la + "&longitude=" + lo + "&current=temperature_2m,weather_code&timezone=auto");
        HttpURLConnection h = (HttpURLConnection) u.openConnection();
        h.setConnectTimeout(8000);
        h.setReadTimeout(8000);
        BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String l;
        while ((l = r.readLine()) != null) sb.append(l);
        r.close();
        JSONObject cur = new JSONObject(sb.toString()).getJSONObject("current");
        JSONObject w = new JSONObject();
        w.put("t", System.currentTimeMillis());
        w.put("temp", cur.getDouble("temperature_2m"));
        w.put("code", cur.getInt("weather_code"));
        w.put("lat", Double.parseDouble(la));
        w.put("lon", Double.parseDouble(lo));
        p.edit().putString("wx", w.toString()).apply();
    }

    /** Latin digits, the way the approved designs show the times. */
    static String fmtL(long t, boolean h24) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
        String mm = (m < 10 ? "0" : "") + m;
        if (h24) return (h < 10 ? "0" : "") + h + ":" + mm;
        return (h % 12 == 0 ? 12 : h % 12) + ":" + mm + (h >= 12 ? " م" : " ص");
    }

    /** The four flat-colour cards: date, big countdown, six prayers. No weather, no bar. */
    static final int[][] THEME_A = {
            {0xFFF19E38, 0xFFFFF6DC, 0xFFE36358, 0xFFFFF6DC},   // orange
            {0xFF161A21, 0xFFF4EFE2, 0xFFC8553D, 0xFFFFF4E8},   // night
            {0xFFF4EDDF, 0xFF2E2419, 0xFFB23F35, 0xFFFFF7EC},   // light
            {0xFF0B6E75, 0xFFFFF3D6, 0xFFD9465B, 0xFFFFF3D6},   // teal
    };

    static void renderA(Context c, int[] ids, int theme) {
        if (ids == null || ids.length == 0) return;
        try {
            if (theme < 0 || theme >= THEME_A.length) theme = 0;
            int bg = THEME_A[theme][0], text = THEME_A[theme][1], pill = THEME_A[theme][2], pillText = THEME_A[theme][3];
            SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
            boolean h24 = true;
            try { h24 = new JSONObject(p.getString("wstyle", "{}")).optBoolean("h24", true); } catch (Throwable t) { }
            String[] d = dates(0);

            RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_a);
            rv.setImageViewBitmap(R.id.bg, rounded(bg, 14));
            rv.setTextViewText(R.id.date, d[1] + " " + d[2] + " " + d[0]);
            rv.setTextViewText(R.id.date2, d[3] + " " + d[4] + " هـ");
            rv.setTextColor(R.id.date, text);
            rv.setTextColor(R.id.date2, text);
            String wxA = wxLine(c);
            rv.setTextViewText(R.id.wx, wxA);
            rv.setViewVisibility(R.id.wx, wxA.length() == 0 ? View.GONE : View.VISIBLE);
            rv.setTextColor(R.id.wx, text);
            rv.setOnClickPendingIntent(R.id.root, openPi(c));

            long now = System.currentTimeMillis();
            JSONArray a = new JSONArray(p.getString("wtimes", "[]"));
            long prev = 0, next = 0;
            int nextIdx = -1;
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                long t = o.getLong("t");
                if (t <= now) prev = t; else { next = t; nextIdx = i; break; }
            }
            int[] nameIds = {R.id.n0, R.id.n1, R.id.n2, R.id.n3, R.id.n4, R.id.n5};
            int[] timeIds = {R.id.t0, R.id.t1, R.id.t2, R.id.t3, R.id.t4, R.id.t5};
            int[] cellIds = {R.id.c0, R.id.c1, R.id.c2, R.id.c3, R.id.c4, R.id.c5};
            for (int i = 0; i < 6; i++) {
                String nm = "", tm = "";
                if (i < a.length()) {
                    JSONObject o = a.getJSONObject(i);
                    nm = o.optString("n", "");
                    tm = fmtL(o.optLong("t", 0), h24);
                }
                boolean on = (i == nextIdx);
                rv.setTextViewText(nameIds[i], nm);
                rv.setTextViewText(timeIds[i], tm);
                rv.setTextColor(nameIds[i], on ? pillText : text);
                rv.setTextColor(timeIds[i], on ? pillText : text);
                // plain colour block: setBackgroundResource is not RemoteViews-safe on every launcher
                rv.setInt(cellIds[i], "setBackgroundColor", on ? pill : 0);
            }
            rv.setTextColor(R.id.label, (text & 0x00FFFFFF) | 0xD9000000);
            rv.setTextColor(R.id.count, text);
            if (next > 0) {
                String nm = (nextIdx >= 0 && nextIdx < a.length()) ? a.getJSONObject(nextIdx).optString("n", "") : "";
                rv.setTextViewText(R.id.label, "المتبقي على أذان " + nm);
                rv.setChronometerCountDown(R.id.count, true);
                rv.setChronometer(R.id.count, SystemClock.elapsedRealtime() + Math.max(0L, next - now), "%s", true);
            } else {
                rv.setTextViewText(R.id.label, "");
                rv.setTextViewText(R.id.count, "--:--");
            }
            update(AppWidgetManager.getInstance(c), ids, rv, "a" + theme);
        } catch (Throwable t) {
            Log.e("huda-widget", "renderA failed", t);
        }
    }

    /** Royal-green card: gradient, khatam-free, two frames that stay clear of the text. */
    static Bitmap bgB(JSONObject st) {
        int w = 300, h = 168;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        int bg1 = Color.parseColor(st.optString("bg1", "#0b3d2e"));
        int bg2 = Color.parseColor(st.optString("bg2", "#13614b"));
        int accent = Color.parseColor(st.optString("accent", "#e0b856"));
        Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        pt.setShader(new android.graphics.LinearGradient(0, 0, w, h, bg1, bg2, android.graphics.Shader.TileMode.CLAMP));
        cv.drawRoundRect(new RectF(0, 0, w, h), 13f * 2.4f, 13f * 2.4f, pt);
        pt.setShader(null);
        pt.setStyle(Paint.Style.STROKE);
        pt.setColor(accent);
        pt.setAlpha(190);
        pt.setStrokeWidth(3f);
        cv.drawRoundRect(new RectF(6 * 2.4f, 6 * 2.4f, w - 6 * 2.4f, h - 6 * 2.4f), 10f * 2.4f, 10f * 2.4f, pt);
        pt.setAlpha(90);
        pt.setStrokeWidth(1.6f);
        cv.drawRoundRect(new RectF(12 * 2.4f, 12 * 2.4f, w - 12 * 2.4f, h - 12 * 2.4f), 7f * 2.4f, 7f * 2.4f, pt);
        // faint khatam stars, the way the approved mockup has them: two squares, one turned 45 degrees
        pt.setStrokeWidth(1.5f);
        pt.setAlpha(24);
        float[][] khat = {{0.15f, 0.27f, 15f}, {0.85f, 0.27f, 15f}, {0.16f, 0.79f, 13f}, {0.84f, 0.79f, 13f}, {0.5f, 0.13f, 9f}};
        for (float[] q : khat) {
            float cx = q[0] * w, cy = q[1] * h, rr = q[2] * 2.4f;
            cv.save();
            cv.rotate(45f, cx, cy);
            cv.drawRect(cx - rr, cy - rr, cx + rr, cy + rr, pt);
            cv.restore();
            cv.drawRect(cx - rr, cy - rr, cx + rr, cy + rr, pt);
        }
        return b;
    }

    /** A small solid card with rounded corners: 128 KB, nowhere near the binder limit. */
    static Bitmap rounded(int color, int radiusDp) {
        int w = 240, h = 134;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        pt.setColor(color);
        cv.drawRoundRect(new RectF(0, 0, w, h), radiusDp * 2.4f, radiusDp * 2.4f, pt);
        return b;
    }

    /** The 250x140dp card. Text is native RemoteViews: the launcher ticks the clock and the countdown. */
    static void renderB(Context c, int[] ids) {
        if (ids == null || ids.length == 0) return;
        try {
            SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
            JSONObject st;
            try { st = new JSONObject(p.getString("wstyle", "{}")); } catch (Throwable t) { st = new JSONObject(); }
            int text = Color.parseColor(st.optString("text", "#f4f1e6"));
            int accent = Color.parseColor(st.optString("accent", "#e0b856"));
            boolean h24 = st.optBoolean("h24", true);
            int hadj = st.optInt("hadj", 0);
            String[] d = dates(hadj);

            RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_b);
            // the background is drawn here, not reused from the app-wide PNG: the frames sit at 6dp/12dp
            // so they never cross the text, and the bitmap stays small enough for the binder
            // the card and its two gold frames are a drawable now (see res/drawable/card_b.xml), measured at the real size

            rv.setCharSequence(R.id.clock, "setFormat24Hour", h24 ? "HH:mm" : "hh:mm");
            rv.setCharSequence(R.id.clock, "setFormat12Hour", h24 ? "HH:mm" : "hh:mm");
            rv.setTextColor(R.id.clock, text);
            rv.setTextViewText(R.id.date, d[1] + " " + d[2] + " " + d[0]);
            rv.setTextViewText(R.id.date2, d[3] + " " + d[4] + " هـ");
            rv.setTextColor(R.id.date, text);
            rv.setTextColor(R.id.date2, accent);

            // one weather line in all five widgets; it disappears without leaving a gap
            String wx = wxLine(c);
            rv.setTextViewText(R.id.wx, wx);
            rv.setViewVisibility(R.id.wx, wx.length() == 0 ? View.GONE : View.VISIBLE);
            rv.setTextColor(R.id.wx, accent);
            rv.setOnClickPendingIntent(R.id.root, openPi(c));

            long now = System.currentTimeMillis();
            JSONArray a = new JSONArray(p.getString("wtimes", "[]"));
            long prev = 0, next = 0;
            int nextIdx = -1;
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                long t = o.getLong("t");
                if (t <= now) { prev = t; } else { next = t; nextIdx = i; break; }
            }
            int[] nameIds = {R.id.n0, R.id.n1, R.id.n2, R.id.n3, R.id.n4, R.id.n5};
            int[] timeIds = {R.id.t0, R.id.t1, R.id.t2, R.id.t3, R.id.t4, R.id.t5};
            int[] cellIds = {R.id.c0, R.id.c1, R.id.c2, R.id.c3, R.id.c4, R.id.c5};
            for (int i = 0; i < 6; i++) {
                String nm = "", tm = "";
                if (i < a.length()) {
                    JSONObject o = a.getJSONObject(i);
                    nm = o.optString("n", "");
                    tm = fmt(o.optLong("t", 0), h24);
                }
                rv.setTextViewText(nameIds[i], nm);
                rv.setTextViewText(timeIds[i], tm);
                rv.setTextColor(nameIds[i], text);
                rv.setTextColor(timeIds[i], text);
                // the highlighted cell is the next prayer, the one the countdown counts to
                rv.setInt(cellIds[i], "setBackgroundColor", i == nextIdx ? 0x1FFFFFFF : 0);
            }

            rv.setTextColor(R.id.label, accent);
            rv.setTextColor(R.id.count, text);
            if (next > 0) {
                String nm = (nextIdx >= 0 && nextIdx < a.length()) ? a.getJSONObject(nextIdx).optString("n", "") : "";
                rv.setTextViewText(R.id.label, "باقي على " + nm);
                rv.setChronometerCountDown(R.id.count, true);
                rv.setChronometer(R.id.count, SystemClock.elapsedRealtime() + Math.max(0L, next - now), "%s", true);
            } else {
                rv.setTextViewText(R.id.label, "");
                rv.setTextViewText(R.id.count, "--:--");
            }
            // progress bar, filled from the right edge
            float fr = (prev > 0 && next > prev) ? Math.max(0f, Math.min(1f, (now - prev) / (float) (next - prev))) : 0f;
            rv.setImageViewBitmap(R.id.bar, bar(fr, accent));
            update(AppWidgetManager.getInstance(c), ids, rv, "b");
        } catch (Throwable t) {
            Log.e("huda-widget", "renderB failed", t);
        }
    }

    /** The bar fills from the right, the way Arabic reads. */
    static Bitmap bar(float fr, int accent) {
        int w = 600, h = 12;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        pt.setColor(0x26FFFFFF);
        cv.drawRoundRect(new RectF(0, 0, w, h), 6, 6, pt);
        pt.setColor(accent);
        float fw = Math.max(12, w * fr);
        cv.drawRoundRect(new RectF(w - fw, 0, w, h), 6, 6, pt);
        return b;
    }

    static final String[] DOW = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
    static final String[] GM = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    static final String[] HM = {"محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"};

    static String[] dates(int hadj) {
        Calendar cal = Calendar.getInstance();
        String dow = DOW[cal.get(Calendar.DAY_OF_WEEK) - 1];
        String gShort = ar(cal.get(Calendar.DAY_OF_MONTH) + " " + GM[cal.get(Calendar.MONTH)]).replace("  ", " ");
        gShort = ar(String.valueOf(cal.get(Calendar.DAY_OF_MONTH))) + " " + GM[cal.get(Calendar.MONTH)];
        String year = ar(String.valueOf(cal.get(Calendar.YEAR)));
        String hShort = "", hYear = "";
        try {
            java.time.LocalDate ld = java.time.LocalDate.now().plusDays(hadj);
            java.time.chrono.HijrahDate hd = java.time.chrono.HijrahDate.from(ld);
            hShort = ar(String.valueOf(hd.get(java.time.temporal.ChronoField.DAY_OF_MONTH))) + " " + HM[hd.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) - 1];
            hYear = ar(String.valueOf(hd.get(java.time.temporal.ChronoField.YEAR)));
        } catch (Throwable t) { }
        return new String[]{dow, gShort, year, hShort, hYear};
    }

    /** The whole card opens the app; people tap anywhere, not on a word. */
    static PendingIntent openPi(Context c) {
        Intent in = new Intent(c, MainActivity.class);
        in.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, 71, in, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** "القاهرة · 19° غائم" — empty when there is no reading newer than 30 minutes, or no city. */
    static String wxLine(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
            String city = p.getString("wcity", "");
            JSONObject w = new JSONObject(p.getString("wx", "{}"));
            if (System.currentTimeMillis() - w.optLong("t", 0) >= 30 * 60000L || !w.has("temp")) return "";
            String t = ar(String.valueOf(Math.round(w.optDouble("temp", 0)))) + "° " + desc(w.optInt("code", -1));
            return city.length() == 0 ? t : city + " · " + t;
        } catch (Throwable t) { return ""; }
    }

    static PendingIntent tapPi(Context c, int code, String kind) {
        Intent in = new Intent(c, TapActivity.class);
        in.putExtra("kind", kind);
        in.setData(android.net.Uri.parse("sadaqa://tap/" + kind));
        in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_HISTORY);
        return PendingIntent.getActivity(c, code, in, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /**
     * The background is handed to the launcher as a content URI, never as a bitmap.
     * A 900x560 ARGB bitmap is 2,016,000 bytes and the widget binder transaction dies at ~1 MB,
     * which is what silently blacked out widgets in another app. The URI is a few hundred bytes.
     */
    static void setBg(Context c, RemoteViews rv, String file) {
        File f = new File(c.getFilesDir(), file);
        if (!f.exists()) return;
        try {
            rv.setImageViewUri(R.id.bg, Uri.parse("content://com.sadaqa.jariya.adhan/widget/" + file));
        } catch (Throwable t) {
            Log.e("huda-widget", "bg uri failed for " + file, t);
        }
    }

    static PendingIntent calPi(Context c, int code) { return tapPi(c, code, "cal"); }

    static PendingIntent clockPi(Context c, int code) { return tapPi(c, code, "clock"); }

    /** One place that pushes a widget update and says out loud when it fails. */
    static void update(AppWidgetManager m, int[] ids, RemoteViews rv, String which) {
        try {
            m.updateAppWidget(ids, rv);
        } catch (Throwable e) {
            String msg = "widget update failed (" + which + ") ids=" + ids.length + ": " + e;
            Log.e("huda-widget", msg, e);
            if (e instanceof android.os.TransactionTooLargeException || String.valueOf(e).contains("TransactionTooLarge")) {
                Log.e("huda-widget", "TRANSACTION TOO LARGE on " + which + " — a bitmap is crossing the binder again", e);
            }
        }
    }

    static RemoteViews tiny(Context c, JSONObject st, int kind, String[] d) {
        String font = st.optString("font", "sans");
        int lay = c.getResources().getIdentifier("widget_t_" + font, "layout", c.getPackageName());
        if (lay == 0) lay = R.layout.widget_t_sans;
        RemoteViews rv = new RemoteViews(c.getPackageName(), lay);
        setBg(c, rv, "widget_bgT.png");
        int text = Color.parseColor(st.optString("text", "#f4f1e6")), accent = Color.parseColor(st.optString("accent", "#e0b856"));
        String t1, t2;
        if (kind == 0) { t1 = d[3]; t2 = d[4] + " هـ"; }
        else if (kind == 1) { t1 = d[1]; t2 = d[0] + " " + d[2] + " م"; }
        else { t1 = d[1] + " " + d[2] + " م"; t2 = d[3] + " " + d[4] + " هـ"; }
        rv.setTextViewText(R.id.t1, t1);
        rv.setTextViewText(R.id.t2, t2);
        rv.setTextColor(R.id.t1, kind == 2 ? text : text);
        rv.setTextColor(R.id.t2, kind == 2 ? accent : accent);
        rv.setOnClickPendingIntent(R.id.root, calPi(c, 20 + kind));
        return rv;
    }

    static void render(Context c) throws Exception {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
        JSONObject st = new JSONObject(p.getString("wstyle", "{}"));
        String[] d = dates(st.optInt("hadj", 0));
        Class[] tinyCls = {WidgetHijri.class, WidgetGreg.class, WidgetBoth.class};
        for (int k = 0; k < 3; k++) {
            int[] ids = m.getAppWidgetIds(new ComponentName(c, tinyCls[k]));
            if (ids.length > 0) { update(m, ids, tiny(c, st, k, d), "tiny"); }
        }
        int[] ids = m.getAppWidgetIds(new ComponentName(c, WidgetProvider.class));
        if (ids.length > 0) { update(m, ids, main(c, st, d, false), "normal"); }
        int[] idl = m.getAppWidgetIds(new ComponentName(c, WidgetLarge.class));
        if (idl.length > 0) { update(m, idl, main(c, st, d, true), "large"); }
    }

    static String left(long ms) {
        long m = Math.max(0, ms / 60000L);
        long h = m / 60, mi = m % 60;
        String hs = h == 0 ? "" : h == 1 ? "ساعة" : h == 2 ? "ساعتان" : h <= 10 ? ar(String.valueOf(h)) + " ساعات" : ar(String.valueOf(h)) + " ساعة";
        String ms2 = mi == 0 ? "" : mi == 1 ? "دقيقة" : mi == 2 ? "دقيقتان" : mi <= 10 ? ar(String.valueOf(mi)) + " دقائق" : ar(String.valueOf(mi)) + " دقيقة";
        if (h == 0 && mi == 0) return "أقل من دقيقة";
        if (h == 0) return ms2;
        if (mi == 0) return hs;
        return hs + " و" + ms2;
    }

    static RemoteViews main(Context c, JSONObject st, String[] d, boolean large) throws Exception {
        SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
        String font = st.optString("font", "sans");
        int text = Color.parseColor(st.optString("text", "#f4f1e6"));
        int accent = Color.parseColor(st.optString("accent", "#e0b856"));
        boolean h24 = st.optBoolean("h24", true);
        String pre = large ? "widget_l_" : "widget_";
        int lay = c.getResources().getIdentifier(pre + font, "layout", c.getPackageName());
        if (lay == 0) lay = large ? R.layout.widget_l_sans : R.layout.widget_sans;
        RemoteViews rv = new RemoteViews(c.getPackageName(), lay);

        setBg(c, rv, large ? "widget_bgL.png" : "widget_bg.png");
        if (large) {
            rv.setTextViewText(R.id.date, d[0] + " " + d[1] + " " + d[2] + " م");
            rv.setTextViewText(R.id.date2, d[3] + " " + d[4] + " هـ");
            rv.setTextColor(R.id.date2, accent);
        } else {
            rv.setTextViewText(R.id.date, d[0] + " " + d[1] + " · " + d[3]);
        }
        rv.setTextColor(R.id.date, text);
        long now = System.currentTimeMillis();
        JSONArray a = new JSONArray(p.getString("wtimes", "[]"));
        String curN = "", nxtN = "";
        long prev = 0, next = 0;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            long t = o.getLong("t");
            if (t <= now) { curN = o.getString("n"); prev = t; }
            else { nxtN = o.getString("n"); next = t; break; }
        }
        rv.setTextColor(R.id.clock, text);
        rv.setCharSequence(R.id.clock, "setFormat24Hour", h24 ? "HH:mm" : "h:mm a");
        rv.setCharSequence(R.id.clock, "setFormat12Hour", h24 ? "HH:mm" : "h:mm a");
        rv.setTextColor(R.id.label, accent);
        rv.setTextColor(R.id.count, text);
        rv.setTextColor(R.id.cur, Color.parseColor(st.optString("prev", "#8fe3ff")));
        rv.setTextColor(R.id.nxt, text);
        rv.setTextColor(R.id.weather, text);
        if (next > 0) {
            rv.setTextViewText(R.id.label, "المتبقي على أذان " + nxtN);
            // self-ticking countdown: the launcher drives it, no alarm and no wakeup needed
            rv.setChronometerCountDown(R.id.count, true);
            rv.setChronometer(R.id.count, SystemClock.elapsedRealtime() + Math.max(0L, next - now), "%s", true);
            rv.setTextViewText(R.id.nxt, "القادمة: " + nxtN + " " + fmt(next, h24));
            String prevLine = "";
            if (prev > 0 && !curN.isEmpty()) {
                Calendar pc = Calendar.getInstance(); pc.setTimeInMillis(prev);
                Calendar nc = Calendar.getInstance(); nc.setTimeInMillis(now);
                boolean sameDay = pc.get(Calendar.YEAR) == nc.get(Calendar.YEAR) && pc.get(Calendar.DAY_OF_YEAR) == nc.get(Calendar.DAY_OF_YEAR);
                prevLine = "الأذان اللي فات: " + curN + " " + fmt(prev, h24) + (sameDay ? "" : " (امبارح)");
            }
            rv.setTextViewText(R.id.cur, prevLine);
            float fr = (prev > 0 && next > prev) ? Math.max(0f, Math.min(1f, (now - prev) / (float) (next - prev))) : 0f;
            Bitmap bar = Bitmap.createBitmap(600, 12, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bar);
            Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
            pt.setColor(text);
            pt.setAlpha(95);
            cv.drawRoundRect(new RectF(0, 0, 600, 12), 6, 6, pt);
            pt.setColor(accent);
            pt.setAlpha(255);
            cv.drawRoundRect(new RectF(0, 0, Math.max(12, 600 * fr), 12), 6, 6, pt);
            rv.setImageViewBitmap(R.id.bar, bar);
        } else {
            rv.setTextViewText(R.id.label, "افتح التطبيق لتحديث المواقيت");
            rv.setChronometer(R.id.count, SystemClock.elapsedRealtime(), "%s", false);
            rv.setTextViewText(R.id.nxt, "");
            rv.setTextViewText(R.id.cur, "");
        }
        String city = p.getString("wcity", "");
        String wt = city;
        try {
            JSONObject w = new JSONObject(p.getString("wx", "{}"));
            if (w.has("temp")) {
                String wd = desc(w.optInt("code", -1));
                wt = (city.isEmpty() ? "" : city + "\n") + ar(String.valueOf(Math.round(w.getDouble("temp")))) + "° " + wd;
                if (now - w.optLong("t", 0) > 3 * 3600000L) wt += " (محفوظ)";
            }
        } catch (Exception e) { }
        rv.setTextViewText(R.id.weather, wt);
        Intent in = new Intent(c, MainActivity.class);
        rv.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 9, in, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        rv.setOnClickPendingIntent(R.id.clock, clockPi(c, 30));
        rv.setOnClickPendingIntent(R.id.date, calPi(c, 31));
        if (large) rv.setOnClickPendingIntent(R.id.date2, calPi(c, 32));
        return rv;
    }
}
