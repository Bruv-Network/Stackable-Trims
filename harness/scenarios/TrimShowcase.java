import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.golem.harness.api.*;

import java.util.ArrayList;
import java.util.List;

// Spawns the showcase row and photographs the stacked trims for checking by eye. The player stands at (0.5, 101, 0.5)
// facing +Z, so `showcase 4` puts the row at z = 4.5, 1.5 apart, from "No trim" at x = 6.5 to "Gold: 12 trims" at x = -5.5.
public class TrimShowcase implements Scenario {
    private static final double ROW_Z = 4.5;
    private static final List<String> LABELS = List.of("No trim", "1 trim (vanilla)", "2 trims", "3 trims", "5 trims",
            "8 trims + glint", "Iron: 3 trims (override)", "Dyed leather: 3 trims", "Gold: 12 trims");

    public void run(Client c) throws Exception {
        c.waitInWorld(120_000);
        c.markLog();
        Fixtures.platform(c, 0, 100, 0, 10);

        c.cmd("stackabletrims showcase 4");
        awaitChat(c, "Spawned 9 showcase armor stands");
        Expect.equal(LABELS, standNames(c), "showcase stand names, east to west");

        c.key("f1");
        try {
            shoot(c, "row", 0.5, -3.5);
            shoot(c, "stacked-2-3-5", 2.0, 1.8);
            shoot(c, "glint-8-and-iron", -1.75, 2.2);
            shoot(c, "dyed-leather-and-gold", -4.75, 2.2);
        } finally {
            c.key("f1");
        }

        c.teleport(0.5, 101, 0.5);
        c.cmd("stackabletrims clear");
        awaitChat(c, "Removed 9 showcase armor stands");
        Expect.equal(List.of(), standNames(c), "stands left after clear");

        Expect.logCleanSinceMark(c, "/(ERROR|FATAL)[]]");
    }

    // Stands at x, seen from z: eye level is y 102.62, the stand's chest about y 102.2.
    private static void shoot(Client c, String name, double x, double z) {
        c.teleport(x, 101, z);
        c.lookAt(x, 102.0, ROW_Z);
        c.waitTicks(10);
        c.screenshot(name);
    }

    private static void awaitChat(Client c, String text) {
        String regex = "\\[CHAT\\] " + text.replace("+", "\\+");
        for (int i = 0; i < 40 && c.logSinceMark(regex).isEmpty(); i++) c.waitTicks(5);
        Expect.that(!c.logSinceMark(regex).isEmpty(), "chat line \"" + text + "\"");
    }

    // Read on the server side so the count does not depend on client entity tracking.
    private static List<String> standNames(Client c) {
        JsonObject query = new JsonObject();
        query.addProperty("radius", 24);
        query.addProperty("type", "armor_stand");
        query.addProperty("server", true);
        JsonArray entities = c.query("entities", query).getAsJsonArray("entities");
        List<JsonObject> stands = new ArrayList<>();
        for (JsonElement e : entities) stands.add(e.getAsJsonObject());
        stands.sort((a, b) -> Double.compare(b.get("x").getAsDouble(), a.get("x").getAsDouble()));
        List<String> names = new ArrayList<>();
        for (JsonObject s : stands) names.add(s.get("name").getAsString());
        return names;
    }
}
