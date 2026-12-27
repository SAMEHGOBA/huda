package com.sadaqa.jariya;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * What a settings file may carry, by name. Pure Java on purpose: the rules are tested off-device.
 *
 * The rule is an allow-list. A key that is not named here never leaves the phone and is never
 * applied from a file, whatever the file says. "Everything except a few" is how an export starts
 * leaking: the few are the keys you remembered on the day.
 *
 * Two kinds of key are deliberately out:
 *  - device facts: the last automatic location fix, widget ids and coordinates, cached times,
 *    updater fields. Restored onto another phone they are quietly wrong.
 *  - files: custom adhan and dua audio, widget images. They were the bulk of the file and a restore
 *    falls back to the bundled adhan, which the app already does.
 */
public final class SettingsPolicy {

    /** The user's own choices, stored by the WebView in localStorage. */
    public static final Set<String> LOCAL = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            "adh", "asound", "astream", "autoLoc", "customName", "ded", "dua", "h12", "ims",
            "loc", "method", "name", "placeSet", "pre", "prevColor", "rem", "sound", "suh", "wg", "radio",
            "kht", "qfs", "qlast", "tasbih", "thaw")));

    /** The user's own choices, stored in the scheduling preferences. */
    public static final Set<String> PREFS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            "asound", "sound", "dua_on", "dua_name")));

    /**
     * Never carried, in either direction, even if an old file still has them.
     * lastAuto is the last automatic location fix: a stale GPS position restored onto another phone
     * is quietly wrong, unlike his chosen place (loc) which is a setting.
     */
    public static final Set<String> BLOCKED = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            "lastAuto", "wtimes", "wcount", "upd_last", "p_url", "p_ver", "p_sha", "p_size", "wgid",
            "widget_ids", "next_alarm", "adhan_custom", "dua_custom")));

    private SettingsPolicy() { }

    public static boolean allowsLocal(String k) { return k != null && !BLOCKED.contains(k) && LOCAL.contains(k); }

    public static boolean allowsPref(String k) { return k != null && !BLOCKED.contains(k) && PREFS.contains(k); }

    public static int allowedCount() { return LOCAL.size() + PREFS.size(); }

    /** A value that points at a file on this phone never travels. */
    static boolean valueOk(Object v) {
        if (!(v instanceof String)) return true;
        String s = (String) v;
        if (s.length() == 0) return false;
        String l = s.trim().toLowerCase();
        return !(l.startsWith("file:") || l.startsWith("content:") || l.startsWith("/data/")
                || l.startsWith("/storage/") || l.startsWith("android.resource:"));
    }

    /** How many keys a map would carry, and how many it would refuse. */
    public static int[] count(Map<String, ?> from, boolean local) {
        int applied = 0, refused = 0;
        if (from != null) for (Map.Entry<String, ?> e : from.entrySet()) {
            boolean ok = (local ? allowsLocal(e.getKey()) : allowsPref(e.getKey())) && valueOk(e.getValue());
            if (ok) applied++; else refused++;
        }
        return new int[]{applied, refused};
    }

    /**
     * Filters a parsed file into the entries that may be applied. Never returns a reason to clear
     * anything: whatever is not here stays exactly as it is on the phone.
     */
    public static Map<String, Object> plan(Map<String, ?> from, boolean local) {
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        if (from == null) return out;
        for (Map.Entry<String, ?> e : from.entrySet()) {
            if ((local ? allowsLocal(e.getKey()) : allowsPref(e.getKey())) && valueOk(e.getValue()))
                out.put(e.getKey(), e.getValue());
        }
        return out;
    }

    /** True when the file carries at least one key we would actually apply. */
    public static boolean usable(Map<String, ?> localMap, Map<String, ?> prefsMap) {
        return !plan(localMap, true).isEmpty() || !plan(prefsMap, false).isEmpty();
    }
}
