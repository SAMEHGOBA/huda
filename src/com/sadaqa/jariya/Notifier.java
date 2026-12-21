package com.sadaqa.jariya;

import android.app.*;
import android.content.*;
import android.media.AudioAttributes;
import android.net.Uri;

public class Notifier {
    static void ensureChannels(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        AudioAttributes aa = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        NotificationChannel a = new NotificationChannel("adhan_v2", "الأذان", NotificationManager.IMPORTANCE_HIGH);
        a.setSound(Uri.parse("android.resource://" + c.getPackageName() + "/" + R_raw_adhan(c)), aa);
        a.enableVibration(true);
        try { nm.deleteNotificationChannel("adhan_v1"); } catch (Throwable t) { }
        NotificationChannel d = new NotificationChannel("default_v1", "تنبيه عادي", NotificationManager.IMPORTANCE_HIGH);
        d.enableVibration(true);
        NotificationChannel s = new NotificationChannel("silent_v1", "بدون صوت", NotificationManager.IMPORTANCE_LOW);
        s.setSound(null, null);
        nm.createNotificationChannel(a);
        nm.createNotificationChannel(d);
        nm.createNotificationChannel(s);
        NotificationChannel z = new NotificationChannel("dhikr_v1", "تذكير بالذكر", NotificationManager.IMPORTANCE_DEFAULT);
        z.enableVibration(false);
        nm.createNotificationChannel(z);
        NotificationChannel pv = new NotificationChannel("pre_v1", "تنبيه قبل الصلاة والسحور", NotificationManager.IMPORTANCE_HIGH);
        pv.enableVibration(true);
        pv.setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI, aa);
        nm.createNotificationChannel(pv);
    }

    static String makeCustomChannel(Context c) {
        ensureChannels(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, 0);
        String old = p.getString("cch", null);
        if (old != null) nm.deleteNotificationChannel(old);
        String id = "custom_" + System.currentTimeMillis();
        AudioAttributes aa = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        NotificationChannel ch = new NotificationChannel(id, "أذان (ملف مخصص)", NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(Uri.parse("content://com.sadaqa.jariya.adhan/custom"), aa);
        ch.enableVibration(true);
        nm.createNotificationChannel(ch);
        p.edit().putString("cch", id).apply();
        return id;
    }

    static void showGeneric(Context c, String title, String text, String channel) {
        ensureChannels(c);
        if (channel == null || channel.length() == 0) channel = "dhikr_v1";
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 61, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        String tx = text == null ? "" : text;
        Notification n = new Notification.Builder(c, channel)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title == null ? "" : title)
                .setContentText(tx)
                .setStyle(new Notification.BigTextStyle().bigText(tx))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify((int) (System.currentTimeMillis() % 100000) + 300000, n);
    }

    static void showDhikr(Context c, String text) {
        ensureChannels(c);
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 8, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, "dhikr_v1")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("ذكر")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify((int) (System.currentTimeMillis() % 100000) + 100000, n);
    }

    static void showAdhkar(Context c, String kind) {
        ensureChannels(c);
        boolean m = "m".equals(kind);
        String title = m ? "أذكار الصباح" : "أذكار المساء";
        String text = m ? "وقت أذكار الصباح. افتح التطبيق واقرأها." : "وقت أذكار المساء. افتح التطبيق واقرأها.";
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra("adh", m ? "m" : "e");
        PendingIntent pi = PendingIntent.getActivity(c, m ? 41 : 42, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, "dhikr_v1")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(m ? 4101 : 4102, n);
    }

    /** Reminder that a prayer is coming in N minutes. */
    static void showPre(Context c, String name, int mins) {
        ensureChannels(c);
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 51, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, "pre_v1")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("قبل أذان " + (name == null ? "" : name) + " بـ " + ar(mins) + " دقيقة")
                .setContentText("جهّز نفسك للصلاة")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(5200, n);
    }

    /** Ramadan suhoor reminder at the time the user chose. */
    static void showSuhoor(Context c, String text) {
        ensureChannels(c);
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 52, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        String t = (text == null || text.length() == 0) ? "وقت السحور" : text;
        Notification n = new Notification.Builder(c, "pre_v1")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("تنبيه السحور")
                .setContentText(t)
                .setStyle(new Notification.BigTextStyle().bigText(t))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(5201, n);
    }

    static String ar(int n) {
        String s = String.valueOf(n), out = "";
        for (int i = 0; i < s.length(); i++) out += "٠١٢٣٤٥٦٧٨٩".charAt(s.charAt(i) - '0');
        return out;
    }

    static int R_raw_adhan(Context c) {
        return c.getResources().getIdentifier("adhan", "raw", c.getPackageName());
    }

    static void show(Context c, String name, String mode, boolean test) {
        if ("adhan".equals(mode) || "custom".equals(mode)) {
            try {
                Intent s = new Intent(c, AdhanService.class);
                s.putExtra("name", name); s.putExtra("mode", mode); s.putExtra("test", test);
                c.startForegroundService(s);
                return;
            } catch (Throwable t) { }
        }
        String ch = "adhan".equals(mode) ? "adhan_v2" : "silent".equals(mode) ? "silent_v1" : "default_v1";
        if ("custom".equals(mode)) ch = c.getSharedPreferences(Scheduler.PREFS, 0).getString("cch", "adhan_v2");
        showChannel(c, name, ch, test);
    }

    static void showChannel(Context c, String name, String ch, boolean test) {
        ensureChannels(c);
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 7, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        String title = test ? "تجربة التنبيه" : "حان الآن موعد أذان " + name;
        Notification n = new Notification.Builder(c, ch)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText("huda")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify((int) (System.currentTimeMillis() % 100000), n);
    }
}
