package com.sadaqa.jariya;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.hardware.*;
import android.hardware.GeomagneticField;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.database.Cursor;
import android.provider.OpenableColumns;
import java.io.*;

public class MainActivity extends Activity implements SensorEventListener {
    WebView web;
    SensorManager sm;
    Sensor rot;
    float declination = 0f;
    double sx = 0, sy = 0;
    boolean first = true;
    long lastPush = 0;
    boolean pendingLocation = false;
    static MainActivity inst = null;
    String pendingLocal = null;
    org.json.JSONObject pendingImport = null;
    java.util.Map<String, byte[]> pendingWidgetFiles = null;

    static void pushJs(final String jsCode) {
        final MainActivity a = inst;
        if (a == null) return;
        a.runOnUiThread(new Runnable() { public void run() {
            try { a.web.evaluateJavascript(jsCode, null); } catch (Throwable t) { }
        }});
    }

    static void push(final String state, final String msg) {
        pushJs("window.onRadio&&window.onRadio(" + org.json.JSONObject.quote(state) + "," + org.json.JSONObject.quote(msg == null ? "" : msg) + ")");
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        inst = this;
        getWindow().setStatusBarColor(0xFF0B3D2E);
        getWindow().setNavigationBarColor(0xFF0B3D2E);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        web.setBackgroundColor(0xFF0B3D2E);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView v, String url) {
                String adh = getIntent().getStringExtra("adh");
                if (adh != null && adh.length() > 0) {
                    getIntent().removeExtra("adh");
                    js("window.openAdhkarCat&&window.openAdhkarCat(" + org.json.JSONObject.quote(adh) + ")");
                }
            }
        });
        web.loadUrl("file:///android_asset/www/index.html");
        try { Updater.restorePending(this); } catch (Throwable t) { }
        try { Updater.check(this, false); } catch (Throwable t) { }
        sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        rot = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        Notifier.ensureChannels(this);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        String adh = i.getStringExtra("adh");
        if (adh != null && adh.length() > 0) js("window.openAdhkarCat&&window.openAdhkarCat(" + org.json.JSONObject.quote(adh) + ")");
    }

    @Override protected void onResume() {
        super.onResume();
        if (rot != null) sm.registerListener(this, rot, SensorManager.SENSOR_DELAY_GAME);
        try { Updater.onResume(this); } catch (Throwable t) { }
        try { Updater.restorePending(this); } catch (Throwable t) { }
        try { Updater.check(this, false); } catch (Throwable t) { }
    }

    @Override protected void onPause() {
        super.onPause();
        sm.unregisterListener(this);
    }

    @Override public void onSensorChanged(SensorEvent e) {
        float[] R = new float[9], R2 = new float[9], o = new float[3];
        SensorManager.getRotationMatrixFromVector(R, e.values);
        if (Math.abs(R[8]) < 0.5f) {
            SensorManager.remapCoordinateSystem(R, SensorManager.AXIS_X, SensorManager.AXIS_Z, R2);
            SensorManager.getOrientation(R2, o);
        } else {
            SensorManager.getOrientation(R, o);
        }
        double az = Math.toDegrees(o[0]) + declination;
        double r = Math.toRadians(az);
        if (first) { sx = Math.sin(r); sy = Math.cos(r); first = false; }
        else { sx += 0.15 * (Math.sin(r) - sx); sy += 0.15 * (Math.cos(r) - sy); }
        long now = SystemClock.uptimeMillis();
        if (now - lastPush < 50) return;
        lastPush = now;
        double h = (Math.toDegrees(Math.atan2(sx, sy)) + 360) % 360;
        js("window.onHeading&&window.onHeading(" + h + ")");
    }

    @Override public void onAccuracyChanged(Sensor s, int a) {
        js("window.onAccuracy&&window.onAccuracy(" + a + ")");
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 79) { doExport(res, data); return; }
        if (ExportHelper.onResult(this, req, res, data)) return;
        if (req == 80) { doImport(res, data); return; }
        if (req != 77 && req != 78) return;
        boolean isDua = req == 78;
        if (res != RESULT_OK || data == null || data.getData() == null) { js("window.onAdhanError&&window.onAdhanError('cancel')"); return; }
        Uri u = data.getData();
        try {
            String name = "audio";
            Cursor q = getContentResolver().query(u, null, null, null, null);
            if (q != null) { if (q.moveToFirst()) { int ix = q.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (ix >= 0) name = q.getString(ix); } q.close(); }
            InputStream in = getContentResolver().openInputStream(u);
            File out = new File(getFilesDir(), isDua ? "dua_custom" : "adhan_custom");
            OutputStream os = new FileOutputStream(out);
            byte[] buf = new byte[65536]; int n; long tot = 0;
            while ((n = in.read(buf)) > 0) { os.write(buf, 0, n); tot += n; if (tot > 30L * 1024 * 1024) throw new IOException("big"); }
            os.close(); in.close();
            if (isDua) {
                getSharedPreferences(Scheduler.PREFS, 0).edit().putString("dua_name", name).putBoolean("dua_on", true).apply();
                js("window.onDuaPicked&&window.onDuaPicked(" + org.json.JSONObject.quote(name) + ")");
            } else {
                Notifier.makeCustomChannel(this);
                js("window.onAdhanPicked&&window.onAdhanPicked(" + org.json.JSONObject.quote(name) + ")");
            }
        } catch (Exception e) {
            js("window.onAdhanError&&window.onAdhanError('fail')");
        }
    }

        /** The full-copy ZIP: settings.json + data.json + the widget backgrounds, one import path. */
        private org.json.JSONObject readBundle(byte[] bytes) throws Exception {
            java.io.File tmp = new java.io.File(getCacheDir(), "huda-import.zip");
            java.io.FileOutputStream fo = new java.io.FileOutputStream(tmp);
            fo.write(bytes); fo.close();
            java.util.Map<String, byte[]> entries;
            try { entries = exportkit.BundleZip.read(tmp); }
            catch (Throwable t) { throw new IllegalArgumentException("shape"); }
            finally { try { tmp.delete(); } catch (Throwable t) { } }
            byte[] setB = entries.get("settings.json");
            byte[] datB = entries.get("data.json");
            if (setB == null) throw new IllegalArgumentException("shape");
            java.util.Map<String, Object> merged = new java.util.LinkedHashMap<String, Object>();
            try { merged.putAll(KitImport.flatten(new String(setB, "UTF-8"))); }
            catch (IllegalArgumentException e) { throw e; }
            catch (Throwable t) { throw new IllegalArgumentException("shape"); }
            if (datB != null) {
                try { merged.putAll(KitImport.flatten(new String(datB, "UTF-8"))); }
                catch (Throwable t) { throw new IllegalArgumentException("shape"); }   // a truncated data.json applies nothing
            }
            java.util.Map<String, byte[]> pngs = new java.util.LinkedHashMap<String, byte[]>();
            for (String n : new String[]{"widget_bg.png", "widget_bgL.png", "widget_bgT.png"}) {
                byte[] b = entries.get(n);
                if (b != null && b.length > 0 && b.length <= 4L * 1024 * 1024) pngs.put(n, b);
            }
            org.json.JSONObject local = new org.json.JSONObject();
            for (java.util.Map.Entry<String, Object> e : merged.entrySet()) {
                try { local.put(e.getKey(), e.getValue()); } catch (Throwable t) { }
            }
            org.json.JSONObject d = new org.json.JSONObject();
            d.put("app", "huda");
            d.put("schema", SettingsIO.SCHEMA);
            d.put("appVersion", "");
            d.put("exportedAt", "");
            d.put("local", local);
            d.put("prefs", new org.json.JSONObject());
            pendingWidgetFiles = pngs;
            return SettingsIO.parse(d.toString());
        }

    void doExport(int res, Intent data) {
        if (res != RESULT_OK || data == null || data.getData() == null) { js("window.onExportError&&window.onExportError('cancel')"); return; }
        String local = pendingLocal; pendingLocal = null;
        try {
            String doc = SettingsIO.build(this, local);
            byte[] bytes = doc.getBytes("UTF-8");
            OutputStream os = getContentResolver().openOutputStream(data.getData());
            os.write(bytes); os.flush(); os.close();
            String name = "";
            try {
                Cursor q = getContentResolver().query(data.getData(), null, null, null, null);
                if (q != null) { if (q.moveToFirst()) { int ix = q.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (ix >= 0) name = q.getString(ix); } q.close(); }
            } catch (Throwable t) { }
            js("window.onExportDone&&window.onExportDone(" + org.json.JSONObject.quote(name) + "," + bytes.length + ")");
        } catch (Exception e) { js("window.onExportError&&window.onExportError('write')"); }
    }

    void doImport(int res, Intent data) {
        if (res != RESULT_OK || data == null || data.getData() == null) { js("window.onImportError&&window.onImportError('cancel')"); return; }
        try {
            InputStream in = getContentResolver().openInputStream(data.getData());
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[65536]; int n; long tot = 0;
            while ((n = in.read(buf)) > 0) { bo.write(buf, 0, n); tot += n; if (tot > 32L * 1024 * 1024) throw new IOException("big"); }
            in.close();
            byte[] bytes = bo.toByteArray();
            boolean isZip = bytes.length > 4 && bytes[0] == 'P' && bytes[1] == 'K';
            org.json.JSONObject doc;
            if (isZip) {
                doc = readBundle(bytes);
            } else {
                String text = new String(bytes, "UTF-8");
                doc = SettingsIO.parse(text);
            }
            pendingImport = doc;
            js("window.onImportSummary&&window.onImportSummary(" + SettingsIO.summary(this, doc).toString() + ")");
        } catch (IllegalArgumentException e) {
            pendingImport = null;
            String code = e.getMessage(); if (code == null || code.length() == 0) code = "shape";
            js("window.onImportError&&window.onImportError(" + org.json.JSONObject.quote(code) + ")");
        } catch (Exception e) {
            pendingImport = null;
            js("window.onImportError&&window.onImportError('read')");
        }
    }

    void js(final String code) {
        runOnUiThread(new Runnable() { public void run() { web.evaluateJavascript(code, null); } });
    }

    @Override public void onBackPressed() {
        web.evaluateJavascript("window.goBack?window.goBack():false", new ValueCallback<String>() {
            public void onReceiveValue(String v) { if (!"true".equals(v)) finish(); }
        });
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (code == 2) {
            if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) fetchLocation();
            else js("window.onLocationError&&window.onLocationError('denied')");
        }
    }

    void fetchLocation() {
        try {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            Location best = null;
            for (String p : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
            if (best != null) { sendLoc(best); return; }
            String prov = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                    : lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER : null;
            if (prov == null) { js("window.onLocationError&&window.onLocationError('off')"); return; }
            lm.requestSingleUpdate(prov, new LocationListener() {
                public void onLocationChanged(Location l) { sendLoc(l); }
                public void onStatusChanged(String s, int i, Bundle b) { }
                public void onProviderEnabled(String s) { }
                public void onProviderDisabled(String s) { }
            }, Looper.getMainLooper());
        } catch (SecurityException e) {
            js("window.onLocationError&&window.onLocationError('denied')");
        }
    }

    void sendLoc(Location l) {
        GeomagneticField g = new GeomagneticField((float) l.getLatitude(), (float) l.getLongitude(), (float) l.getAltitude(), System.currentTimeMillis());
        declination = g.getDeclination();
        js("window.onLocation&&window.onLocation(" + l.getLatitude() + "," + l.getLongitude() + ")");
    }

    class Bridge {
        @JavascriptInterface public void requestLocation() {
            runOnUiThread(new Runnable() { public void run() {
                if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, 2);
                else fetchLocation();
            }});
        }
        @JavascriptInterface public boolean hasResume() {
            android.content.SharedPreferences p = getSharedPreferences(Scheduler.PREFS, 0);
            return p.getInt("r_pos", 0) > 0 && System.currentTimeMillis() - p.getLong("r_at", 0) < 90L * 60000L;
        }
        @JavascriptInterface public String resumeName() {
            return getSharedPreferences(Scheduler.PREFS, 0).getString("r_name", "");
        }
        @JavascriptInterface public void resumeAdhan() {
            try { Intent i = new Intent(MainActivity.this, AdhanService.class); i.setAction("RESUME"); startService(i); } catch (Throwable t) { }
        }
        @JavascriptInterface public void dropResume() {
            getSharedPreferences(Scheduler.PREFS, 0).edit().remove("r_pos").remove("r_at").remove("r_name").remove("r_phase").remove("r_custom").remove("r_test").apply();
        }
        @JavascriptInterface public boolean hasLocationPermission() {
            return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
        @JavascriptInterface public void autoLocate() {
            runOnUiThread(new Runnable() { public void run() {
                if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) fetchLocation();
            }});
        }
        @JavascriptInterface public void setDeclination(double lat, double lon) {
            declination = new GeomagneticField((float) lat, (float) lon, 0f, System.currentTimeMillis()).getDeclination();
        }
        @JavascriptInterface public boolean hasCompass() { return rot != null; }
        @JavascriptInterface public void schedulePrayers(String json, String mode, String rem) { Scheduler.save(MainActivity.this, json, mode, rem); }
        @JavascriptInterface public void saveWidget(String style, String png, String pngL, String pngT, String times, String city, String lat, String lon) {
            try {
                String[] names = {"widget_bg.png", "widget_bgL.png", "widget_bgT.png"};
                String[] data = {png, pngL, pngT};
                for (int i = 0; i < 3; i++) {
                    if (data[i] == null || data[i].length() == 0) continue;
                    byte[] d = android.util.Base64.decode(data[i], android.util.Base64.DEFAULT);
                    FileOutputStream o = new FileOutputStream(new File(getFilesDir(), names[i]));
                    o.write(d);
                    o.close();
                }
                getSharedPreferences(Scheduler.PREFS, 0).edit().putString("wstyle", style).putString("wtimes", times)
                        .putString("wcity", city).putString("wlat", lat).putString("wlon", lon).apply();
                WidgetUpdater.updateAll(MainActivity.this, null);
            } catch (Exception e) { }
        }
        @JavascriptInterface public void setAdhanStream(String s) { getSharedPreferences(Scheduler.PREFS, 0).edit().putString("astream", s).apply(); }
        @JavascriptInterface public void testAlarm() { Scheduler.testAlarm(MainActivity.this); }
        @JavascriptInterface public boolean batteryOk() {
            return ((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
        }
        @JavascriptInterface public void batteryExempt() {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(i); } catch (Exception e) { }
        }
        @JavascriptInterface public void pickAdhan() {
            runOnUiThread(new Runnable() { public void run() {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("audio/*");
                try { startActivityForResult(i, 77); } catch (Exception e) { js("window.onAdhanError&&window.onAdhanError()"); }
            }});
        }
        @JavascriptInterface public void testNotification(String mode) { Notifier.show(MainActivity.this, "", mode, true); }
        @JavascriptInterface public void vibrate(int ms) {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v != null) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
        }
        @JavascriptInterface public boolean exactAlarmsAllowed() {
            return Build.VERSION.SDK_INT < 31 || ((AlarmManager) getSystemService(ALARM_SERVICE)).canScheduleExactAlarms();
        }
        @JavascriptInterface public boolean notificationsAllowed() {
            return Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }
        @JavascriptInterface public void openAppSettings() {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }
        @JavascriptInterface public void openAlarmSettings() {
            Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { startActivity(i); } catch (Exception e) { }
        }
        @JavascriptInterface public void pickDua() {
            runOnUiThread(new Runnable() { public void run() {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("audio/*");
                try { startActivityForResult(i, 78); } catch (Exception e) { js("window.onAdhanError&&window.onAdhanError()"); }
            }});
        }
        @JavascriptInterface public void radioStart() { radioPlay(String.valueOf(RadioService.station)); }
        @JavascriptInterface public void radioPlay(String s) {
            try {
                int i = Integer.parseInt(s);
                if (i < 0 || i >= RadioService.STATIONS.length) i = 0;
                Intent it = new Intent(MainActivity.this, RadioService.class);
                it.putExtra("station", i);
                startForegroundService(it);
            } catch (Throwable t) { js("window.onRadio&&window.onRadio('error','مقدرتش أبدأ التشغيل.')"); }
        }
        @JavascriptInterface public void radioStop() {
            try { stopService(new Intent(MainActivity.this, RadioService.class)); } catch (Throwable t) { }
        }
        @JavascriptInterface public boolean radioPlaying() { return RadioService.playing; }
        @JavascriptInterface public String radioStation() { return String.valueOf(RadioService.station); }
        @JavascriptInterface public String radioStations() {
            StringBuilder b = new StringBuilder("[");
            for (int i = 0; i < RadioService.STATIONS.length; i++) {
                if (i > 0) b.append(",");
                b.append(org.json.JSONObject.quote(RadioService.STATIONS[i][0]));
            }
            return b.append("]").toString();
        }
        @JavascriptInterface public void checkUpdate() { Updater.check(MainActivity.this, true); }
        @JavascriptInterface public void checkUpdateQuiet() { Updater.check(MainActivity.this, false); }
        @JavascriptInterface public void installUpdate() { Updater.install(MainActivity.this); }
        @JavascriptInterface public void exportStart(String json) { ExportHelper.start(MainActivity.this, json); }
        @JavascriptInterface public String appVersion() { return SettingsIO.versionName(MainActivity.this); }
        @JavascriptInterface public void openUrl(String url) {
            try {
                if (url == null) return;
                String u = url.trim();
                if (!u.startsWith("http://") && !u.startsWith("https://")) return;
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(u));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Throwable t) { }
        }
        @JavascriptInterface public void setTravel(boolean on, int km) {
            getSharedPreferences(Scheduler.PREFS, 0).edit().putBoolean("travel_on", on).putInt("travel_km", km).apply();
        }
        @JavascriptInterface public void setAdhanSound(String key) {
            getSharedPreferences(Scheduler.PREFS, 0).edit().putString("asound", key == null || key.length() == 0 ? "adhan" : key).apply();
        }
        @JavascriptInterface public void setDuaOn(boolean on) {
            getSharedPreferences(Scheduler.PREFS, 0).edit().putBoolean("dua_on", on).apply();
        }
        @JavascriptInterface public void exportSettings(String localJson) {
            pendingLocal = localJson;
            runOnUiThread(new Runnable() { public void run() {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, "huda-settings-" + new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date()) + ".json");
                android.net.Uri drv = driveRoot();
                if (drv != null) i.putExtra("android.provider.extra.INITIAL_URI", drv);
                try { startActivityForResult(i, 79); } catch (Exception e) { js("window.onExportError&&window.onExportError('open')"); }
            }});
        }
        @JavascriptInterface public void importSettings() {
            runOnUiThread(new Runnable() { public void run() {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain", "application/octet-stream"});
                android.net.Uri drv2 = driveRoot();
                if (drv2 != null) i.putExtra("android.provider.extra.INITIAL_URI", drv2);
                try { startActivityForResult(i, 80); } catch (Exception e) { js("window.onImportError&&window.onImportError('open')"); }
            }});
        }
        /** The Drive provider's root, so the picker opens there instead of at Downloads. */
        private android.net.Uri driveRoot() {
            try {
                for (android.content.pm.ProviderInfo pi : getPackageManager().queryContentProviders(null, 0, 0)) {
                    if (pi.authority != null && pi.authority.contains("com.google.android.apps.docs.storage")) {
                        return android.provider.DocumentsContract.buildRootUri(pi.authority, "root");
                    }
                }
            } catch (Throwable t) { }
            return null;
        }

        @JavascriptInterface public void openDrive() {
            runOnUiThread(new Runnable() { public void run() {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://drive.google.com/drive/my-drive"));
                    i.setPackage("com.google.android.apps.docs");
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    return;
                } catch (Throwable t) { }
                try {
                    Intent w = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://drive.google.com/drive/my-drive"));
                    w.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(w);
                } catch (Throwable t) { js("window.onDriveError&&window.onDriveError()"); }
            }});
        }

        @JavascriptInterface public void applyImport() {
            final org.json.JSONObject doc = pendingImport;
            pendingImport = null;
            if (doc == null) { js("window.onImportError&&window.onImportError('shape')"); return; }
            new Thread(new Runnable() { public void run() {
                boolean ok = true;
                try { SettingsIO.apply(MainActivity.this, doc); } catch (Throwable t) { ok = false; }
                final boolean fok = ok;
                runOnUiThread(new Runnable() { public void run() {
                    if (fok) {
                        if (pendingWidgetFiles != null) {
                            for (java.util.Map.Entry<String, byte[]> e : pendingWidgetFiles.entrySet()) {
                                try {
                                    java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(getFilesDir(), e.getKey()));
                                    o.write(e.getValue()); o.close();
                                } catch (Throwable t) { }
                            }
                            pendingWidgetFiles = null;
                        }
                        // only the allow-listed keys reach localStorage; nothing else is written
                        org.json.JSONObject localOut = new org.json.JSONObject();
                        java.util.Map<String, Object> plan = SettingsPolicy.plan(SettingsIO.toMap(doc.optJSONObject("local")), true);
                        for (java.util.Map.Entry<String, Object> e : plan.entrySet()) {
                            try { localOut.put(e.getKey(), e.getValue()); } catch (Throwable t) { }
                        }
                        js("window.applyLocal&&window.applyLocal(" + localOut.toString() + ")");
                    }
                    else js("window.onImportError&&window.onImportError('apply')");
                }});
            }}).start();
        }
        @JavascriptInterface public void cancelImport() { pendingImport = null; }
        @JavascriptInterface public boolean duaExists() { return new File(getFilesDir(), "dua_custom").length() > 0; }
        @JavascriptInterface public String duaName() { return getSharedPreferences(Scheduler.PREFS, 0).getString("dua_name", ""); }
        @JavascriptInterface public void clearDua() {
            try { new File(getFilesDir(), "dua_custom").delete(); } catch (Throwable t) { }
            getSharedPreferences(Scheduler.PREFS, 0).edit().putString("dua_name", "").putBoolean("dua_on", false).apply();
        }
        @JavascriptInterface public void previewDua() {
            try {
                Intent s = new Intent(MainActivity.this, AdhanService.class);
                s.putExtra("mode", "dua"); s.putExtra("test", true);
                startForegroundService(s);
            } catch (Throwable t) { }
        }
        /** Hijri (Umm al-Qura) for today .. today+days-1, as [[y,m,d],...]. Same calendar the widgets use. */
        @JavascriptInterface public String hijriRange(int days, int hadj) {
            org.json.JSONArray out = new org.json.JSONArray();
            try {
                java.time.LocalDate ld = java.time.LocalDate.now();
                for (int i = 0; i < days; i++) {
                    java.time.chrono.HijrahDate hd = java.time.chrono.HijrahDate.from(ld.plusDays(i + (long) hadj));
                    org.json.JSONArray a = new org.json.JSONArray();
                    a.put(hd.get(java.time.temporal.ChronoField.YEAR));
                    a.put(hd.get(java.time.temporal.ChronoField.MONTH_OF_YEAR));
                    a.put(hd.get(java.time.temporal.ChronoField.DAY_OF_MONTH));
                    out.put(a);
                }
            } catch (Throwable t) { }
            return out.toString();
        }
    }
}
