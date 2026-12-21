package com.sadaqa.jariya;

import android.content.*;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (i.getBooleanExtra("gen", false)) {
            try { Notifier.showGeneric(c, i.getStringExtra("ti"), i.getStringExtra("tx"), i.getStringExtra("ch")); } catch (Throwable t) { }
            return;
        }
        try { Travel.check(c); } catch (Throwable t) { }
        int pre = i.getIntExtra("pre", 0);
        if (pre > 0) {
            try { Notifier.showPre(c, i.getStringExtra("name"), pre); } catch (Throwable t) { }
            return;
        }
        if (i.getBooleanExtra("suh", false)) {
            try { Notifier.showSuhoor(c, i.getStringExtra("text")); } catch (Throwable t) { }
            return;
        }
        String adh = i.getStringExtra("adh");
        if (adh != null && adh.length() > 0) {
            try { Notifier.showAdhkar(c, adh); } catch (Throwable t) { }
            return;
        }
        if (i.getBooleanExtra("rem", false)) {
            Notifier.showDhikr(c, i.getStringExtra("text"));
            if (i.getBooleanExtra("refill", false)) { try { Scheduler.scheduleReminders(c); } catch (Throwable t) { } }
            return;
        }
        String mode = c.getSharedPreferences(Scheduler.PREFS, 0).getString("mode", "adhan");
        if (!"off".equals(mode)) {
            try { Notifier.show(c, i.getStringExtra("name"), mode, false); }
            catch (Throwable t) { try { Notifier.show(c, i.getStringExtra("name"), "default", false); } catch (Throwable t2) { } }
        }
        try { WidgetUpdater.updateAll(c, goAsync()); } catch (Throwable t) { }
    }
}
