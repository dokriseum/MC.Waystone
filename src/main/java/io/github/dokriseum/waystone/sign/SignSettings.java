package io.github.dokriseum.waystone.sign;

import io.github.dokriseum.waystone.config.ConfigReader;
import java.util.List;
import org.bukkit.Material;

/** Einstellungen aus dem Abschnitt {@code sign}. */
public record SignSettings(
        boolean required,
        List<String> globalWords,
        List<String> localWords,
        String nameColor,
        List<String> extraLines,
        Material nameIcon,
        Material globalIcon,
        Material localIcon) {

    public static SignSettings read(ConfigReader config) {
        return new SignSettings(
                config.bool("required"),
                config.strings("global-words"),
                config.strings("local-words"),
                config.string("name-color"),
                config.strings("extra-lines"),
                config.item("name-icon"),
                config.item("global-icon"),
                config.item("local-icon"));
    }
}
