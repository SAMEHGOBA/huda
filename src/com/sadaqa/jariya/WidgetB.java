package com.sadaqa.jariya;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/** The 250x140dp card: clock, weather, date, progress bar, six prayers, countdown. */
public class WidgetB extends AppWidgetProvider {
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, android.os.Bundle o) {
        WidgetUpdater.renderB(c, new int[]{id});
    }
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        WidgetUpdater.renderB(c, ids);
        // the launcher's 30-minute tick is what keeps the weather line fresh: fetch when stale, re-render
        try { WidgetUpdater.updateAll(c, null); } catch (Throwable t) { }
    }
}
