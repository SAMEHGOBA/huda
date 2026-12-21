package com.sadaqa.jariya;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;

/** Invisible trampoline: tries several ways to open the calendar or clock, else opens the app itself. */
public class TapActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String kind = getIntent().getStringExtra("kind");
        if ("stopopen".equals(kind)) {
            try { Intent st = new Intent(this, AdhanService.class); st.setAction("STOP"); startService(st); } catch (Throwable t) { }
            try { Intent in = new Intent(this, MainActivity.class); in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP); startActivity(in); } catch (Throwable t) { }
            finish();
            return;
        }
        boolean ok = "clock".equals(kind) ? clock() : cal();
        if (!ok) {
            try {
                Intent in = new Intent(this, MainActivity.class);
                in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(in);
            } catch (Throwable t) { }
        }
        finish();
    }

    boolean go(Intent in) {
        try { in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(in); return true; }
        catch (Throwable t) { return false; }
    }

    boolean pkg(String[] ps) {
        for (String p : ps) {
            try {
                Intent in = getPackageManager().getLaunchIntentForPackage(p);
                if (in != null && go(in)) return true;
            } catch (Throwable t) { }
        }
        return false;
    }

    boolean cal() {
        if (go(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("content://com.android.calendar/time/" + System.currentTimeMillis())))) return true;
        try { if (go(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))) return true; } catch (Throwable t) { }
        return pkg(new String[]{"com.google.android.calendar", "com.samsung.android.calendar", "com.android.calendar", "com.miui.calendar", "com.xiaomi.calendar", "com.oneplus.calendar", "com.huawei.calendar", "com.coloros.calendar", "com.oppo.calendar", "com.vivo.calendar"});
    }

    boolean clock() {
        if (go(new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS))) return true;
        return pkg(new String[]{"com.google.android.deskclock", "com.sec.android.app.clockpackage", "com.android.deskclock", "com.oneplus.deskclock", "com.huawei.deskclock", "com.coloros.alarmclock", "com.vivo.alarmclock", "com.miui.clock"});
    }
}
