package io.github.dokriseum.waystone.menu;

import io.github.dokriseum.waystone.config.ConfigReader;
import java.util.List;
import org.bukkit.Material;

/** Einstellungen aus dem Abschnitt {@code menu}. */
public record MenuSettings(
        String title,
        int rows,
        boolean groupByWorld,
        Sort sort,
        Material icon,
        String entryName,
        List<String> entryLore,
        Material previousIcon,
        Material nextIcon,
        Material fillerIcon) {

    public enum Sort {
        NAME,
        DISTANCE,
        CREATED
    }

    /** Das Feld {@code icon} ist {@code null}, wenn der untere Block als Bild dient (AUTO). */
    public static MenuSettings read(ConfigReader config) {
        return new MenuSettings(
                config.string("title"),
                config.integer("rows", 1, 5),
                config.bool("group-by-world"),
                config.choice(Sort.class, "sort"),
                config.string("icon").trim().equalsIgnoreCase("AUTO") ? null : config.item("icon"),
                config.string("entry-name"),
                config.strings("entry-lore"),
                config.item("previous-icon"),
                config.item("next-icon"),
                config.item("filler-icon"));
    }
}
