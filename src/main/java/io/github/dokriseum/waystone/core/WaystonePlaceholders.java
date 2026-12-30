package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.model.Scope;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.World;

/**
 * Die Platzhalter, die zu jedem Wegschrein gehören: {name}, {owner}, {world}, {x}, {y}, {z},
 * {visibility} und {scope}.
 */
public final class WaystonePlaceholders {

    private WaystonePlaceholders() {}

    /** @return veränderbare Map, damit Aufrufer eigene Platzhalter ergänzen können */
    public static Map<String, String> of(Waystone waystone, WaystoneApi api) {
        Messages messages = api.messages();
        String world = waystone.pos().world().map(World::getName).orElse(waystone.worldName());
        Map<String, String> values = new HashMap<>();
        values.put("name", waystone.name());
        values.put("owner", waystone.ownerName());
        values.put("world", api.worlds().name(world));
        values.put("x", Integer.toString(waystone.pos().x()));
        values.put("y", Integer.toString(waystone.pos().y()));
        values.put("z", Integer.toString(waystone.pos().z()));
        values.put("visibility", messages.text(waystone.isPublic() ? "word-public" : "word-private"));
        values.put("scope", scope(waystone.scope(), messages));
        return values;
    }

    public static String scope(Scope scope, Messages messages) {
        return messages.text(scope == Scope.GLOBAL ? "word-global" : "word-local");
    }
}
