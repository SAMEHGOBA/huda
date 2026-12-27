import com.sadaqa.jariya.KitImport;
import com.sadaqa.jariya.SettingsPolicy;
import exportkit.Counts;
import exportkit.ExportPolicy;
import exportkit.SettingsBundle;

import java.util.*;

/** Export then import into an empty state: his settings AND his counters must come back. */
public class ExportRoundTripTest {
    static int fails = 0;
    static void check(String n, boolean ok) { System.out.printf("%-60s %s%n", n, ok ? "ok" : "FAIL"); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        Map<String, Object> phone = new LinkedHashMap<String, Object>();
        phone.put("method", 5);
        phone.put("loc", "{\"lat\":30.0,\"lon\":31.2,\"name\":\"القاهرة\"}");
        phone.put("customName", "huda");
        phone.put("asound", "adhan");
        phone.put("tasbih", 33);
        phone.put("thaw", 120);
        phone.put("kht", "{\"done\":3,\"all\":30}");
        phone.put("qfs", 12);
        phone.put("qlast", "2:255");
        phone.put("lastAuto", "30.01,31.21");        // device fact, must not travel

        Counts counts = new Counts();
        String kitJson = SettingsBundle.write("com.sadaqa.jariya", phone,
                new ExportPolicy(SettingsPolicy.LOCAL, SettingsPolicy.BLOCKED), counts);

        check("lastAuto absent from the export", !kitJson.contains("lastAuto"));
        check("export refused the blocked key (1)", counts.refused() == 1);

        Map<String, Object> back = KitImport.flatten(kitJson);
        check("kit-shaped file parses", !back.isEmpty());

        Map<String, Object> intoEmpty = new LinkedHashMap<String, Object>();
        intoEmpty.putAll(SettingsPolicy.plan(back, true));

        check("counters restored: tasbih=33", Integer.valueOf(33).equals(intoEmpty.get("tasbih")));
        check("counters restored: thaw=120", Integer.valueOf(120).equals(intoEmpty.get("thaw")));
        check("khatma restored", "{\"done\":3,\"all\":30}".equals(intoEmpty.get("kht")));
        check("quran position restored (qfs=12, qlast=2:255)",
                Integer.valueOf(12).equals(intoEmpty.get("qfs")) && "2:255".equals(intoEmpty.get("qlast")));
        check("settings restored: method=5, customName, place",
                Integer.valueOf(5).equals(intoEmpty.get("method")) && "huda".equals(intoEmpty.get("customName"))
                        && String.valueOf(intoEmpty.get("loc")).contains("القاهرة"));
        check("lastAuto did not come back", !intoEmpty.containsKey("lastAuto"));
        check("everything else unchanged in an untouched key", !intoEmpty.containsKey("wtimes"));

        // a truncated data.json must apply nothing
        boolean threw = false;
        try { KitImport.flatten("{\"app\":\"huda\",\"version\":2,\"prefs\":{\"tasbih\":{\"t\":\"i\",\"v\":33"); }
        catch (Throwable t) { threw = true; }
        check("truncated data.json refuses to parse", threw);

        // a file with nothing we know applies nothing
        check("foreign kit file -> nothing usable",
                !SettingsPolicy.usable(KitImport.flatten("{\"prefs\":{\"zzz\":{\"t\":\"s\",\"v\":\"x\"}}}"), new HashMap<String, Object>()));

        System.out.println(fails == 0 ? "ALL PASS" : ("FAILED " + fails));
        if (fails > 0) System.exit(1);
    }
}
