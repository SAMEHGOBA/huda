package com.sadaqa.jariya;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

public class WidgetA1 extends AppWidgetProvider {
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, android.os.Bundle o) {
        WidgetUpdater.renderA(c, new int[]{id}, 0);
    }
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        WidgetUpdater.renderA(c, ids, 0);
    }
}
