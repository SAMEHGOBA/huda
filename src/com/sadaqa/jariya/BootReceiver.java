package com.sadaqa.jariya;

import android.content.*;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Scheduler.scheduleAll(c); WidgetUpdater.updateAll(c, null); WidgetProvider.scheduleTick(c); }
}
