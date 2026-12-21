package com.sadaqa.jariya;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.media.*;
import android.os.*;
import java.io.File;
import android.content.res.AssetFileDescriptor;

/** Plays the adhan on the media (default) or alarm stream, then the optional post-adhan file.
 *  A manual stop keeps the playback point, so the adhan can be continued from where it stopped.
 *  A phone call pauses it and it carries on by itself when the call ends. */
public class AdhanService extends Service {
    MediaPlayer mp;
    static final String CH = "adhan_play_v2";
    static final String CH2 = "adhan_resume_v1";
    static final String A_STOP = "STOP";
    static final String A_DISMISS = "DISMISS";
    static final String A_RESUME = "RESUME";
    /** A saved point older than this is dropped: resuming Fajr's adhan at noon makes no sense. */
    static final long RESUME_TTL = 90L * 60000L;

    /* what is playing right now, so a stop can describe it */
    int curPhase = 0;          /* 0 = adhan, 1 = post-adhan audio */
    String curName = "";
    boolean curCustom = false; /* adhan comes from the user's own file */
    boolean curTest = false;

    Handler h;
    AudioManager am;
    boolean pausedForCall = false;
    int pausedAt = 0;
    Runnable poll;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int id) {
        String act = in == null || in.getAction() == null ? "" : in.getAction();
        if (A_STOP.equals(act)) { saveResume(); stopAll(); postResume(); return START_NOT_STICKY; }
        if (A_DISMISS.equals(act)) { saveResume(); stopAll(); return START_NOT_STICKY; }
        if (A_RESUME.equals(act)) { if (!resumePlay()) stopAll(); return START_NOT_STICKY; }

        String name = in == null ? "" : in.getStringExtra("name");
        String mode = in == null ? "" : in.getStringExtra("mode");
        boolean custom = "custom".equals(mode);
        boolean duaOnly = "dua".equals(mode);
        boolean test = in != null && in.getBooleanExtra("test", false);
        clearResume();
        if (!startNote(name, test, duaOnly)) { stopAll(); return START_NOT_STICKY; }
        try {
            if (duaOnly) {
                playDua(name, test, 0);
            } else {
                playAdhan(name, custom, test, 0);
            }
        } catch (Throwable t) { fail(name, test); }
        startPolling();
        return START_NOT_STICKY;
    }

    boolean startNote(String name, boolean test, boolean duaOnly) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CH, "تشغيل الأذان", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setSound(null, null);
            nm.createNotificationChannel(ch);
            Intent open = new Intent(this, TapActivity.class);
            open.putExtra("kind", "stopopen");
            open.setData(android.net.Uri.parse("sadaqa://tap/stopopen"));
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_HISTORY);
            PendingIntent pi = PendingIntent.getActivity(this, 7, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Intent st = new Intent(this, AdhanService.class);
            st.setAction(A_STOP);
            PendingIntent sp = PendingIntent.getService(this, 6, st, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Intent dis = new Intent(this, AdhanService.class);
            dis.setAction(A_DISMISS);
            PendingIntent dp = PendingIntent.getService(this, 9, dis, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            String title = duaOnly ? "صوت بعد الأذان" : (test ? "تجربة الأذان" : "حان الآن موعد أذان " + name);
            Notification.Builder nb = new Notification.Builder(this, CH)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle(title)
                    .setContentText("huda")
                    .setContentIntent(pi)
                    .addAction(new Notification.Action.Builder(null, "إيقاف", sp).build())
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setOngoing(false)
                    .setDeleteIntent(dp);
            if (Build.VERSION.SDK_INT >= 31) nb.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
            Notification n = nb.build();
            if (Build.VERSION.SDK_INT >= 29) startForeground(31, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(31, n);
            return true;
        } catch (Throwable t) { return false; }
    }

    /** The notification that stays after a manual stop and offers to carry on. */
    void postResume() {
        SharedPreferences p = getSharedPreferences(Scheduler.PREFS, 0);
        int pos = p.getInt("r_pos", 0);
        long at = p.getLong("r_at", 0);
        if (pos <= 0 || System.currentTimeMillis() - at > RESUME_TTL) return;
        String nm = p.getString("r_name", "");
        try {
            NotificationManager mgr = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CH2, "استكمال الأذان", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setSound(null, null);
            mgr.createNotificationChannel(ch);
            Intent rs = new Intent(this, AdhanService.class);
            rs.setAction(A_RESUME);
            PendingIntent rp = PendingIntent.getService(this, 8, rs, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Intent open = new Intent(this, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent op = PendingIntent.getActivity(this, 10, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            String t = nm.length() > 0 ? "أذان " + nm + " متوقف" : "الأذان متوقف";
            Notification n = new Notification.Builder(this, CH2)
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle(t)
                    .setContentText("دوس استكمال يكمّل من حيث وقف")
                    .setContentIntent(op)
                    .addAction(new Notification.Action.Builder(null, "استكمال", rp).build())
                    .setAutoCancel(true)
                    .setCategory(Notification.CATEGORY_STATUS)
                    .build();
            mgr.notify(32, n);
        } catch (Throwable t) { }
    }

    /** Remember where playback was when it was stopped by hand. */
    void saveResume() {
        if (mp == null) return;
        int pos = 0;
        try { pos = mp.getCurrentPosition(); } catch (Throwable t) { return; }
        if (pausedForCall && pausedAt > 0) pos = pausedAt;
        pos = pos - 1500;              /* back up a little so the last words repeat instead of being clipped */
        if (pos < 0) pos = 0;
        if (pos == 0) { clearResume(); return; }
        try {
            getSharedPreferences(Scheduler.PREFS, 0).edit()
                    .putInt("r_pos", pos)
                    .putLong("r_at", System.currentTimeMillis())
                    .putString("r_name", curName)
                    .putInt("r_phase", curPhase)
                    .putBoolean("r_custom", curCustom)
                    .putBoolean("r_test", curTest)
                    .apply();
        } catch (Throwable t) { }
    }

    void clearResume() {
        try { getSharedPreferences(Scheduler.PREFS, 0).edit().remove("r_pos").remove("r_at").remove("r_name").remove("r_phase").remove("r_custom").remove("r_test").apply(); } catch (Throwable t) { }
        try { ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(32); } catch (Throwable t) { }
    }

    /** Carry on from the saved point: the adhan at its point, or the post-adhan audio at its own point. */
    boolean resumePlay() {
        SharedPreferences p = getSharedPreferences(Scheduler.PREFS, 0);
        int pos = p.getInt("r_pos", 0);
        long at = p.getLong("r_at", 0);
        if (pos <= 0 || System.currentTimeMillis() - at > RESUME_TTL) { clearResume(); return false; }
        int phase = p.getInt("r_phase", 0);
        String name = p.getString("r_name", "");
        boolean test = p.getBoolean("r_test", false);
        boolean custom = p.getBoolean("r_custom", false);
        if (!startNote(name, test, phase == 1)) return false;
        try {
            if (phase == 1) playDua(name, test, pos);
            else playAdhan(name, custom, test, pos);
        } catch (Throwable t) { fail(name, test); return false; }
        clearResume();
        startPolling();
        return true;
    }

    void newPlayer() {
        if (mp != null) { try { mp.release(); } catch (Throwable t) { } }
        mp = new MediaPlayer();
        String stream = getSharedPreferences(Scheduler.PREFS, 0).getString("astream", "media");
        mp.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage("alarm".equals(stream) ? AudioAttributes.USAGE_ALARM : AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
        mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            public boolean onError(MediaPlayer m, int w, int e) { stopAll(); return true; }
        });
    }

    void playAdhan(final String name, boolean custom, final boolean test, int startMs) throws Exception {
        File cf = new File(getFilesDir(), "adhan_custom");
        if (custom && cf.exists() && cf.length() > 0) { playFile(cf, name, test, true, startMs); return; }
        String key = getSharedPreferences(Scheduler.PREFS, 0).getString("asound", "adhan");
        int rid = getResources().getIdentifier(key, "raw", getPackageName());
        if (rid == 0) rid = Notifier.R_raw_adhan(this);
        AssetFileDescriptor a = getResources().openRawResourceFd(rid);
        curPhase = 0; curName = name; curCustom = false; curTest = test;
        newPlayer();
        mp.setDataSource(a.getFileDescriptor(), a.getStartOffset(), a.getLength());
        a.close();
        mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            public void onCompletion(MediaPlayer m) { afterAdhan(name, test); }
        });
        mp.prepare();
        if (startMs > 0) mp.seekTo(startMs);
        mp.start();
    }

    void playFile(File f, final String name, final boolean test, final boolean isAdhan, int startMs) throws Exception {
        curPhase = isAdhan ? 0 : 1; curName = name; curCustom = isAdhan; curTest = test;
        newPlayer();
        mp.setDataSource(f.getAbsolutePath());
        mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            public void onCompletion(MediaPlayer m) { if (isAdhan) afterAdhan(name, test); else stopAll(); }
        });
        mp.prepare();
        if (startMs > 0) mp.seekTo(startMs);
        mp.start();
    }

    /** When the adhan ends, play the post-adhan audio if enabled: the user's own file first, else the bundled one. */
    void afterAdhan(String name, boolean test) {
        try {
            boolean on = getSharedPreferences(Scheduler.PREFS, 0).getBoolean("dua_on", true);
            if (on) { playDua(name, test, 0); return; }
        } catch (Throwable t) { }
        stopAll();
    }

    /** User-picked file wins; otherwise the bundled recording that ships inside the app. */
    void playDua(final String name, final boolean test, int startMs) throws Exception {
        File d = duaFile();
        if (d != null) { playFile(d, name, test, false, startMs); return; }
        int rid = getResources().getIdentifier("dua_shaarawy", "raw", getPackageName());
        if (rid == 0) { stopAll(); return; }
        AssetFileDescriptor a = getResources().openRawResourceFd(rid);
        curPhase = 1; curName = name; curCustom = false; curTest = test;
        newPlayer();
        mp.setDataSource(a.getFileDescriptor(), a.getStartOffset(), a.getLength());
        a.close();
        mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            public void onCompletion(MediaPlayer m) { stopAll(); }
        });
        mp.prepare();
        if (startMs > 0) mp.seekTo(startMs);
        mp.start();
    }

    File duaFile() {
        File f = new File(getFilesDir(), "dua_custom");
        return (f.exists() && f.length() > 0) ? f : null;
    }

    /** Playback failed: fall back to a normal notification that carries the adhan sound through its channel. */
    void fail(String name, boolean test) {
        try { Notifier.showChannel(this, name, "adhan_v2", test); } catch (Throwable t) { }
        stopAll();
    }

    /** A call (ringing or in progress) pauses the adhan; when it ends the adhan carries on by itself.
     *  A stop pressed by hand is different: that one waits for the user to tap استكمال. */
    void startPolling() {
        try {
            if (h == null) h = new Handler(Looper.getMainLooper());
            if (am == null) am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (poll == null) poll = new Runnable() {
                public void run() {
                    if (mp == null) return;
                    try {
                        int mode = am == null ? AudioManager.MODE_NORMAL : am.getMode();
                        boolean inCall = mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION || mode == AudioManager.MODE_RINGTONE;
                        if (inCall && mp.isPlaying()) {
                            pausedAt = mp.getCurrentPosition();
                            pausedForCall = true;
                            mp.pause();
                        } else if (!inCall && pausedForCall && !mp.isPlaying()) {
                            pausedForCall = false;
                            mp.seekTo(pausedAt);
                            mp.start();
                        }
                    } catch (Throwable t) { }
                    if (mp != null && h != null) h.postDelayed(this, 700);
                }
            };
            h.removeCallbacks(poll);
            h.postDelayed(poll, 700);
        } catch (Throwable t) { }
    }

    void stopAll() {
        if (h != null && poll != null) { try { h.removeCallbacks(poll); } catch (Throwable t) { } }
        try { if (mp != null) { mp.release(); mp = null; } } catch (Throwable t) { }
        try { stopForeground(true); } catch (Throwable t) { }
        try { ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(31); } catch (Throwable t) { }
        stopSelf();
    }

    @Override public void onDestroy() {
        if (h != null && poll != null) { try { h.removeCallbacks(poll); } catch (Throwable t) { } }
        try { if (mp != null) mp.release(); } catch (Throwable t) { }
        super.onDestroy();
    }
}
