package com.sadaqa.jariya;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import exportkit.BundleZip;
import exportkit.Counts;
import exportkit.ExportPolicy;
import exportkit.Json;
import exportkit.SettingsBundle;

/** Builds one ZIP with the app itself, the allow-listed settings and the data the user made. */
public class ExportHelper {
    static final String APP = "com.sadaqa.jariya";

    /** Settings that may travel. Nothing outside these lists is ever written. */
    static final Set<String> SETTINGS = new HashSet<String>(Arrays.asList(
            "adh", "asound", "astream", "autoLoc", "customName", "ded", "dua", "h12", "ims",
            "loc", "method", "name", "placeSet", "pre", "prevColor", "rem", "sound", "suh", "wg", "radio"));
    /** What the user created while using the app. */
    static final Set<String> DATA = new HashSet<String>(Arrays.asList(
            "kht", "qfs", "qlast", "tasbih", "thaw", "lastAuto"));
    static final Set<String> BLOCKED = new HashSet<String>();

    static final int REQ = 4311;
    static String pending = null;

    static void start(MainActivity a, String json) {
        pending = json;
        try {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/zip");
            i.putExtra(Intent.EXTRA_TITLE, fileName(a));
            a.startActivityForResult(i, REQ);
        } catch (Throwable t) {
            pending = null;
            push("{\"state\":\"fail\"}");
        }
    }

    static String fileName(MainActivity a) {
        String v = "";
        try { v = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName; } catch (Throwable t) { }
        String d = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        return "huda-" + v + "-" + d + ".zip";
    }

    static boolean onResult(final MainActivity a, int req, int res, Intent data) {
        if (req != REQ) return false;
        if (res != Activity.RESULT_OK || data == null || data.getData() == null) {
            pending = null;
            push("{\"state\":\"cancel\"}");
            return true;
        }
        final Uri uri = data.getData();
        final String json = pending;
        pending = null;
        push("{\"state\":\"working\"}");
        new Thread(new Runnable() {
            public void run() { build(a, uri, json); }
        }).start();
        return true;
    }

    @SuppressWarnings("unchecked")
    static void build(MainActivity a, Uri uri, String json) {
        File tmp = null;
        try {
            Map<String, Object> root = json == null ? new LinkedHashMap<String, Object>() : Json.parseObject(json);
            Map<String, Object> settings = (Map<String, Object>) root.get("settings");
            Map<String, Object> data = (Map<String, Object>) root.get("data");
            if (settings == null) settings = new LinkedHashMap<String, Object>();
            if (data == null) data = new LinkedHashMap<String, Object>();

            Counts cs = new Counts();
            Counts cd = new Counts();
            String settingsJson = SettingsBundle.write(APP, settings, new ExportPolicy(SETTINGS, BLOCKED), cs);
            String dataJson = SettingsBundle.write(APP, data, new ExportPolicy(DATA, BLOCKED), cd);

            Map<String, byte[]> entries = new LinkedHashMap<String, byte[]>();
            entries.put("data.json", dataJson.getBytes("UTF-8"));
            // the widget backgrounds live in filesDir and are not in the settings file; the ZIP carries them
            for (String n : new String[]{"widget_bg.png", "widget_bgL.png", "widget_bgT.png"}) {
                File wf = new File(a.getFilesDir(), n);
                if (wf.exists() && wf.length() > 0 && wf.length() <= 4L * 1024 * 1024) {
                    byte[] wb = new byte[(int) wf.length()];
                    java.io.DataInputStream din = new java.io.DataInputStream(new java.io.FileInputStream(wf));
                    din.readFully(wb); din.close();
                    entries.put(n, wb);
                }
            }
            byte[] apk = readApk(a);
            if (apk != null && apk.length > 0) entries.put("huda.apk", apk);

            String ver = "";
            try { ver = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName; } catch (Throwable t) { }
            String readme = BundleZip.readme("huda", ver, apk == null ? null : sha256(apk));

            tmp = new File(a.getCacheDir(), "huda-export.zip");
            BundleZip.write(tmp, readme, settingsJson, entries);

            InputStream in = new java.io.FileInputStream(tmp);
            OutputStream out = a.getContentResolver().openOutputStream(uri);
            if (out == null) throw new java.io.IOException("no stream");
            byte[] b = new byte[65536];
            int n;
            long total = 0;
            while ((n = in.read(b)) > 0) { out.write(b, 0, n); total += n; }
            out.flush();
            out.close();
            in.close();

            StringBuilder sb = new StringBuilder("{\"state\":\"ok\"");
            sb.append(",\"applied\":").append(cs.applied + cd.applied);
            sb.append(",\"refused\":").append(cs.refused() + cd.refused());
            sb.append(",\"apk\":").append(apk == null ? 0 : apk.length);
            sb.append(",\"bytes\":").append(total);
            sb.append("}");
            push(sb.toString());
        } catch (Throwable t) {
            push("{\"state\":\"fail\"}");
        } finally {
            if (tmp != null) { try { tmp.delete(); } catch (Throwable t) { } }
        }
    }

    static byte[] readApk(MainActivity a) {
        try {
            String path = a.getPackageManager().getApplicationInfo(a.getPackageName(), 0).sourceDir;
            File f = new File(path);
            if (!f.exists()) return null;
            byte[] out = new byte[(int) f.length()];
            java.io.DataInputStream in = new java.io.DataInputStream(new java.io.FileInputStream(f));
            in.readFully(out);
            in.close();
            return out;
        } catch (Throwable t) { return null; }
    }

    static String sha256(byte[] b) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            StringBuilder sb = new StringBuilder();
            for (byte x : md.digest(b)) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Throwable t) { return ""; }
    }

    static void push(String json) {
        MainActivity.pushJs("window.onExport&&window.onExport(" + json + ")");
    }
}
