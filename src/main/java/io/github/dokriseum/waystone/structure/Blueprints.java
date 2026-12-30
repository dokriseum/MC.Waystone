package io.github.dokriseum.waystone.structure;

import io.github.dokriseum.waystone.config.ConfigReader;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

/** Alle Baupläne aus dem Abschnitt {@code structures}. */
public final class Blueprints {

    private List<Blueprint> blueprints = List.of();

    public void configure(ConfigReader config) {
        List<Blueprint> loaded = new ArrayList<>();
        for (String id : config.keys()) {
            ConfigReader section = config.section(id);
            Blueprint blueprint = new Blueprint(id, section.blocks("base"), section.blocks("activator"));
            if (blueprint.base().isEmpty() || blueprint.activator().isEmpty()) {
                config.warn(id, "dieser Bauplan ist unvollständig und wird übersprungen");
            } else {
                loaded.add(blueprint);
            }
        }
        if (loaded.isEmpty()) {
            config.warn("", "es gibt keinen gültigen Bauplan, niemand kann Wegschreine bauen");
        }
        blueprints = List.copyOf(loaded);
    }

    public boolean matches(Material base, Material activator) {
        return blueprints.stream().anyMatch(blueprint -> blueprint.matches(base, activator));
    }

    public List<Blueprint> all() {
        return blueprints;
    }
}
