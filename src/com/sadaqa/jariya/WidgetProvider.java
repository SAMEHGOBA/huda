package com.sadaqa.jariya;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

public class WidgetProvider extends AppWidgetProvider {
    static final String TICK = "com.sadaqa.jariya.TICK";

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        WidgetUpdater.updateAll(c, goAsync());
        scheduleTick(c);
    }

    @Override public void onEnabled(Context c) { scheduleTick(c); }

    @Override public void onDisabled(Context c) {
        if (!any(c)) ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(tickIntent(c));
    }

    static boolean any(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        Class[] cl = {WidgetProvider.class, WidgetLarge.class, WidgetHijri.class, WidgetGreg.class, WidgetBoth.class};
        for (Class k : cl) if (m.getAppWidgetIds(new ComponentName(c, k)).length > 0) return true;
        return false;
    }

    @Override public void onReceive(Context c, Intent i) {
        if (TICK.equals(i.getAction())) {
            WidgetUpdater.updateAll(c, goAsync());
            scheduleTick(c);
        } else super.onReceive(c, i);
    }

    static PendingIntent tickIntent(Context c) {
        Intent in = new Intent(c, WidgetProvider.class).setAction(TICK);
        return PendingIntent.getBroadcast(c, 55, in, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void scheduleTick(Context c) {
        if (!any(c)) return;
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0); cal.set(java.util.Calendar.MINUTE, 0); cal.set(java.util.Calendar.SECOND, 5); cal.set(java.util.Calendar.MILLISECOND, 0);
        long at = Math.min(System.currentTimeMillis() + 300000L, cal.getTimeInMillis());
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).setAndAllowWhileIdle(AlarmManager.RTC, at, tickIntent(c));
    }
}
