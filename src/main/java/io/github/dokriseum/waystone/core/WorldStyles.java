package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.config.Text;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.World;

/** Name, Bild und Reihenfolge der Welten, Abschnitt {@code worlds}. */
public final class WorldStyles {

    private record Style(String name, Material icon) {}

    private final Map<String, Style> styles = new LinkedHashMap<>();

    public void configure(ConfigReader config) {
        styles.clear();
        for (String world : config.keys()) {
            ConfigReader section = config.section(world);
            styles.put(world, new Style(Text.color(section.string("name")), section.item("icon")));
        }
    }

    /** Anzeigename. Ohne Eintrag in der Konfiguration ist es der echte Name der Welt. */
    public String name(String world) {
        Style style = styles.get(world);
        return style == null || style.name().isEmpty() ? world : style.name();
    }

    public Material icon(World world) {
        Style style = styles.get(world.getName());
        if (style != null && !style.icon().isAir()) {
            return style.icon();
        }
        return switch (world.getEnvironment()) {
            case NETHER -> Material.NETHERRACK;
            case THE_END -> Material.END_STONE;
            default -> Material.GRASS_BLOCK;
        };
    }

    /** Platz in der Reihenfolge der Konfiguration. Unbekannte Welten kommen ans Ende. */
    public int order(String world) {
        int index = List.copyOf(styles.keySet()).indexOf(world);
        return index < 0 ? Integer.MAX_VALUE : index;
    }
}
