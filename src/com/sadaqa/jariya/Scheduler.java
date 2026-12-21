package com.sadaqa.jariya;

import android.app.*;
import android.content.*;
import org.json.*;

public class Scheduler {
    static final String PREFS = "sadaqa";

    static void save(Context c, String prayers, String mode, String rem) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        cancelAll(c);
        p.edit().putString("times", prayers).putString("mode", mode).putString("rem", rem).apply();
        scheduleAll(c);
    }

    static void cancelAll(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        int n = p.getInt("count", 0), r = p.getInt("rcount", 0);
        for (int i = 0; i < n; i++) am.cancel(pending(c, 1000 + i, "", "", false));
        for (int i = 0; i < r; i++) am.cancel(pending(c, 5000 + i, "", "", true));
    }

    static PendingIntent pending(Context c, int code, String name, String text, boolean rem) {
        return pending(c, code, name, text, rem, "");
    }

    static PendingIntent pending(Context c, int code, String name, String text, boolean rem, String adh) {
        Intent in = new Intent(c, AlarmReceiver.class);
        in.putExtra("name", name);
        in.putExtra("text", text);
        in.putExtra("rem", rem);
        if (adh != null && adh.length() > 0) in.putExtra("adh", adh);
        return PendingIntent.getBroadcast(c, code, in, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static int run(Context c, String json, int base, boolean rem, boolean exact) {
        PendingIntent show = PendingIntent.getActivity(c, 12, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long now = System.currentTimeMillis();
        int count = 0;
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                long t = o.getLong("t");
                count = i + 1;
                if (t <= now) continue;
                String adh = o.optString("k", "");
                Intent bi = new Intent(c, AlarmReceiver.class);
                bi.putExtra("name", o.optString("n", ""));
                bi.putExtra("text", o.optString("x", ""));
                bi.putExtra("rem", rem);
                if (!adh.isEmpty()) bi.putExtra("adh", adh);
                String ti = o.optString("ti", "");
                if (ti.length() > 0) {
                    bi.putExtra("ti", ti);
                    bi.putExtra("tx", o.optString("tx", ""));
                    bi.putExtra("gen", true);
                    bi.putExtra("ch", o.optString("ch", "dhikr_v1"));
                }
                int preM = o.optInt("pre", 0);
                if (preM > 0) bi.putExtra("pre", preM);
                if (o.optBoolean("suh", false)) bi.putExtra("suh", true);
                PendingIntent pi = PendingIntent.getBroadcast(c, base + i, bi, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                if (o.optBoolean("inexact", false)) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
                else if (exact && adh.isEmpty()) am.setAlarmClock(new AlarmManager.AlarmClockInfo(t, show), pi);
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi);
            }
        } catch (JSONException e) { }
        return count;
    }

    static void testAlarm(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent show = PendingIntent.getActivity(c, 12, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        am.setAlarmClock(new AlarmManager.AlarmClockInfo(System.currentTimeMillis() + 10000, show), pending(c, 9999, "اختبار", "", false));
    }

    static void scheduleAll(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        
        int n = run(c, p.getString("times", "[]"), 1000, false, true);
        p.edit().putInt("count", n).apply();
        scheduleReminders(c);
    }

    static final int MAXREM = 350;

    /** Builds the next batch of dhikr reminders from the saved config. The last one of the batch asks the app to refill. */
    static void scheduleReminders(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        int old = p.getInt("rcount", 0);
        for (int i = 0; i < old; i++) am.cancel(pending(c, 5000 + i, "", "", true));
        int count = 0;
        try {
            String raw = p.getString("rem", "{}");
            if (!raw.trim().startsWith("{")) { p.edit().putInt("rcount", 0).apply(); return; }
            JSONObject cfg = new JSONObject(raw);
            JSONArray pool = cfg.optJSONArray("pool");
            if (!cfg.optBoolean("on", false) || pool == null || pool.length() == 0) { p.edit().putInt("rcount", 0).apply(); return; }
            boolean random = "random".equals(cfg.optString("mode", "fixed"));
            int every = Math.max(5, cfg.optInt("every", 120)), n = Math.max(1, cfg.optInt("n", 10));
            int from = cfg.optInt("from", 8) * 60, to = cfg.optInt("to", 22) * 60;
            if (to < from) to = from;
            long now = System.currentTimeMillis() + 5000;
            java.util.Calendar day = java.util.Calendar.getInstance();
            day.set(java.util.Calendar.HOUR_OF_DAY, 0); day.set(java.util.Calendar.MINUTE, 0); day.set(java.util.Calendar.SECOND, 0); day.set(java.util.Calendar.MILLISECOND, 0);
            java.util.ArrayList<Long> times = new java.util.ArrayList<Long>();
            for (int d = 0; d < 14 && times.size() < MAXREM; d++) {
                java.util.ArrayList<Integer> mins = new java.util.ArrayList<Integer>();
                if (random) {
                    java.util.Random r = new java.util.Random(day.getTimeInMillis() / 86400000L * 31 + n);
                    int span = to - from + 1;
                    java.util.HashSet<Integer> set = new java.util.HashSet<Integer>();
                    while (set.size() < Math.min(n, span)) set.add(from + r.nextInt(span));
                    mins.addAll(set);
                    java.util.Collections.sort(mins);
                } else {
                    for (int m = from; m <= to; m += every) mins.add(m);
                }
                for (int m : mins) {
                    long t = day.getTimeInMillis() + m * 60000L;
                    if (t > now && times.size() < MAXREM) times.add(t);
                }
                day.add(java.util.Calendar.DAY_OF_YEAR, 1);
            }
            for (int i = 0; i < times.size(); i++) {
                String txt = pool.optString((int) ((times.get(i) / 60000L + i * 7) % pool.length()), "");
                Intent in = new Intent(c, AlarmReceiver.class);
                in.putExtra("name", ""); in.putExtra("text", txt); in.putExtra("rem", true);
                if (i == times.size() - 1) in.putExtra("refill", true);
                PendingIntent pi = PendingIntent.getBroadcast(c, 5000 + i, in, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, times.get(i), pi);
                count = i + 1;
            }
        } catch (Throwable e) { }
        p.edit().putInt("rcount", count).apply();
    }
}
