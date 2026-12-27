package com.sadaqa.jariya;

import java.util.LinkedHashMap;
import java.util.Map;

import exportkit.Json;

/**
 * Reads the full-copy ZIP's two JSON files back into the same flat map the settings file uses.
 * Pure Java: the kit shape is {app, version, prefs:{key:{t,v}}}, and this unwraps it without
 * trusting it - a malformed file throws, and the caller then applies nothing.
 */
public final class KitImport {

    private KitImport() { }

    /** @return key -> value, with the kit's type tag unwrapped. Throws on anything malformed. */
    public static Map<String, Object> flatten(String json) throws Exception {
        if (json == null || json.trim().length() == 0) throw new IllegalArgumentException("empty");
        Map<String, Object> root;
        try { root = Json.parseObject(json); }
        catch (Throwable t) { throw new IllegalArgumentException("shape"); }
        Object prefsObj = root.get("prefs");
        if (!(prefsObj instanceof Map)) throw new IllegalArgumentException("shape");
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        for (Map.Entry<?, ?> e : ((Map<?, ?>) prefsObj).entrySet()) {
            String key = String.valueOf(e.getKey());
            Object v = e.getValue();
            if (!(v instanceof Map)) throw new IllegalArgumentException("shape");
            Map<?, ?> typed = (Map<?, ?>) v;
            String t = String.valueOf(typed.get("t"));
            Object raw = typed.get("v");
            if ("b".equals(t)) out.put(key, raw instanceof Boolean ? raw : Boolean.valueOf(String.valueOf(raw)));
            else if ("i".equals(t)) out.put(key, raw instanceof Number ? Integer.valueOf(((Number) raw).intValue()) : Integer.valueOf(String.valueOf(raw).trim()));
            else if ("l".equals(t)) out.put(key, raw instanceof Number ? Long.valueOf(((Number) raw).longValue()) : Long.valueOf(String.valueOf(raw).trim()));
            else if ("s".equals(t)) out.put(key, raw == null ? "" : String.valueOf(raw));
            else throw new IllegalArgumentException("shape");
        }
        return out;
    }
}
