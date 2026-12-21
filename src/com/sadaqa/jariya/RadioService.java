package com.sadaqa.jariya;

import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;

import java.util.HashMap;
import java.util.Map;

/** Plays Quran radio inside the app. Each station lists its stream URLs in order; the next one is tried automatically. */
public class RadioService extends Service {
    static final String[][] STATIONS = {
        {"إذاعة القرآن الكريم — مصر",
         "https://service.webvideocore.net/CL1olYogIrDWvwqiIKK7eCxOS4PStqG9DuEjAr2ZjZQtvS3d4y9r0cvRhvS17SGN/a_7a4vuubc6mo8.m3u8",
         "https://stream.zeno.fm/tv0x28xvyc9uv"},
        {"إذاعة القرآن الكريم — السعودية",
         "https://stream.radiojar.com/0tpy1h0kxtzuv"},
        {"تراتيل",
         "https://backup.qurango.net/radio/tarateel"},
        {"تفسير القرآن",
         "https://backup.qurango.net/radio/tafseer"}
    };
    static final String CH = "radio_v1";
    static final String ACT_STOP = "com.sadaqa.jariya.RADIO_STOP";
    static boolean playing = false;
    static int station = 0;
    static String lastError = "";

    MediaPlayer mp;
    AudioManager am;
    int urlIdx = 0;
    AudioManager.OnAudioFocusChangeListener focus;

    @Override public void onCreate() {
        super.onCreate();
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        focus = new AudioManager.OnAudioFocusChangeListener() {
            public void onAudioFocusChange(int f) {
                if (f == AudioManager.AUDIOFOCUS_LOSS || f == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stopSelf();
            }
        };
    }

    @Override public int onStartCommand(Intent i, int flags, int startId) {
        if (i != null && ACT_STOP.equals(i.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (i != null && i.hasExtra("station")) {
            int s = i.getIntExtra("station", 0);
            if (s >= 0 && s < STATIONS.length) station = s;
        }
        urlIdx = 0;
        startForeground(7, note("جارٍ التشغيل..."));
        play();
        return START_NOT_STICKY;
    }

    void play() {
        release();
        String[] urls = STATIONS[station];
        if (urlIdx + 1 >= urls.length) { fail(); return; }
        final String url = urls[urlIdx + 1];
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            Map<String, String> h = new HashMap<String, String>();
            h.put("User-Agent", "Mozilla/5.0 (Linux; Android 13) huda/2.22");
            if (url.indexOf("zeno.fm") >= 0) h.put("Referer", "https://zeno.fm/");
            mp.setDataSource(this, Uri.parse(url), h);
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                public void onPrepared(MediaPlayer m) {
                    int r = am.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
                    m.start();
                    playing = true;
                    update(note("شغالة الآن"));
                    MainActivity.push("playing", STATIONS[station][0]);
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                public boolean onError(MediaPlayer m, int what, int extra) {
                    nextUrl();
                    return true;
                }
            });
            mp.prepareAsync();
        } catch (Throwable t) {
            nextUrl();
        }
    }

    void nextUrl() {
        release();
        urlIdx++;
        if (urlIdx < STATIONS[station].length - 1) play();
        else fail();
    }

    void fail() {
        lastError = "net";
        playing = false;
        MainActivity.push("error", "مقدرتش أشغّل البث. اتأكد من النت وجرّب تاني.");
        stopSelf();
    }

    Notification note(String text) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm.getNotificationChannel(CH) == null) {
            NotificationChannel ch = new NotificationChannel(CH, "إذاعة القرآن الكريم", NotificationManager.IMPORTANCE_LOW);
            ch.setSound(null, null);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 71, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Intent stop = new Intent(this, RadioService.class).setAction(ACT_STOP);
        PendingIntent ps = PendingIntent.getService(this, 72, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, CH)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(STATIONS[station][0])
                .setContentText(text)
                .setContentIntent(pi)
                .addAction(new Notification.Action.Builder(null, "إيقاف", ps).build())
                .setOngoing(true)
                .build();
    }

    void update(Notification n) {
        try { ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(7, n); } catch (Throwable t) { }
    }

    void release() {
        try { if (mp != null) { mp.reset(); mp.release(); } } catch (Throwable t) { }
        mp = null;
    }

    @Override public void onDestroy() {
        playing = false;
        release();
        try { am.abandonAudioFocus(focus); } catch (Throwable t) { }
        try { stopForeground(true); } catch (Throwable t) { }
        MainActivity.push("stopped", "");
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
