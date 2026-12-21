package com.sadaqa.jariya;

import android.content.*;
import android.location.Location;
import android.location.LocationManager;

/** Travel mode: when the phone is far from the saved place, tell him the times are stale. The silent update happens when the app opens. */
public class Travel {
    static final long GAP = 12L * 3600000L;

    static void check(final Context c) {
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            try {
                SharedPreferences p = app.getSharedPreferences(Scheduler.PREFS, 0);
                if (!p.getBoolean("travel_on", false)) return;
                int km = p.getInt("travel_km", 50);
                double la = Double.parseDouble(p.getString("wlat", "0"));
                double lo = Double.parseDouble(p.getString("wlon", "0"));
                if (la == 0 && lo == 0) return;
                LocationManager lm = (LocationManager) app.getSystemService(Context.LOCATION_SERVICE);
                if (lm == null) return;
                Location best = null;
                String[] provs = {"gps", "network", "passive"};
                for (String pr : provs) {
                    try {
                        Location l = lm.getLastKnownLocation(pr);
                        if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                    } catch (Throwable t) { }
                }
                if (best == null || System.currentTimeMillis() - best.getTime() > 6L * 3600000L) return;
                float[] d = new float[1];
                Location.distanceBetween(la, lo, best.getLatitude(), best.getLongitude(), d);
                float dist = d[0] / 1000f;
                if (dist < km) return;
                long last = p.getLong("travel_last", 0);
                if (System.currentTimeMillis() - last < GAP) return;
                p.edit().putLong("travel_last", System.currentTimeMillis()).apply();
                String city = p.getString("wcity", "مكانك");
                Notifier.showGeneric(app, "انت بعيد عن " + city + " بحوالي " + Math.round(dist) + " كم",
                        "المواقيت محسوبة على " + city + ". افتح التطبيق مرة والمواقيت هتتحدّث على مكانك لوضع السفر.", "dhikr_v1");
            } catch (Throwable t) { }
        }}).start();
    }
}
