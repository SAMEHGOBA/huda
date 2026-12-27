import com.sadaqa.jariya.SettingsPolicy;
import java.util.*;

/** The allow-list rules, tested off-device. Any failure here means a settings file can leak or wipe. */
public class SettingsPolicyTest {
    static int fails = 0;

    static void check(String name, boolean ok) {
        System.out.printf("%-58s %s%n", name, ok ? "ok" : "FAIL");
        if (!ok) fails++;
    }

    static Map<String, Object> m(Object... kv) {
        Map<String, Object> x = new LinkedHashMap<String, Object>();
        for (int i = 0; i < kv.length; i += 2) x.put((String) kv[i], kv[i + 1]);
        return x;
    }

    public static void main(String[] a) {
        // 1. a foreign key never travels
        check("foreign key (clipboard_text) refused",
                SettingsPolicy.plan(m("clipboard_text", "secret", "method", 5), true).size() == 1);

        // 2. an unknown key never travels
        check("unknown key (future_feature_x) refused",
                SettingsPolicy.plan(m("future_feature_x", true), true).isEmpty());

        // 3. device facts are blocked, in both directions
        check("blocked lastAuto not exported",
                !SettingsPolicy.allowsLocal("lastAuto") && SettingsPolicy.plan(m("lastAuto", "30.0,31.0"), true).isEmpty());
        check("blocked updater fields not exported",
                !SettingsPolicy.allowsPref("p_url") && !SettingsPolicy.allowsPref("upd_last"));
        check("blocked widget ids not exported", !SettingsPolicy.allowsPref("wgid"));

        // 4. an empty file leaves settings untouched
        check("empty file -> nothing usable", !SettingsPolicy.usable(m(), m()));

        // 5. a foreign/truncated file leaves settings untouched
        check("foreign file -> nothing usable", !SettingsPolicy.usable(m("foo", 1), m("bar", 2)));

        // 6. the user's own choices round-trip
        Map<String, Object> local = m("loc", "{\"lat\":30.0,\"name\":\"القاهرة\"}", "method", 5, "asound", "adhan");
        Map<String, Object> plan = SettingsPolicy.plan(local, true);
        check("allow-listed local keys round-trip (3)", plan.size() == 3 && "adhan".equals(plan.get("asound")));
        Map<String, Object> prefs = m("asound", "adhan", "dua_on", true);
        check("allow-listed prefs round-trip (2)", SettingsPolicy.plan(prefs, false).size() == 2);

        // 7. a path value never travels, even under an allowed key
        check("path value refused under an allowed key",
                SettingsPolicy.plan(m("loc", "/storage/emulated/0/x.json"), true).isEmpty());

        // 8. counts are reported, not swallowed
        int[] c = SettingsPolicy.count(m("method", 5, "junk", 1, "lastAuto", 2), true);
        check("counts: 1 applied, 2 refused", c[0] == 1 && c[1] == 2);

        System.out.println(fails == 0 ? "ALL PASS" : ("FAILED " + fails));
        if (fails > 0) System.exit(1);
    }
}
