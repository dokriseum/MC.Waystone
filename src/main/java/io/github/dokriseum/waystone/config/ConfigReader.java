package io.github.dokriseum.waystone.config;

import io.github.dokriseum.waystone.structure.MaterialSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Liest einen Abschnitt der config.yml und prüft jeden Wert.
 *
 * <p>Fehlt ein Wert oder ist er ungültig, gilt der Wert aus der mitgelieferten config.yml. Ungültige
 * Werte landen mit vollem Pfad als Warnung in der Konsole. Die Standardwerte stehen dadurch nur an
 * einer Stelle.
 */
public final class ConfigReader {

    private final ConfigurationSection user;
    private final ConfigurationSection defaults;
    private final String path;
    private final Consumer<String> warnings;

    /**
     * @param user     Einstellungen des Servers, darf {@code null} sein
     * @param defaults mitgelieferte Einstellungen, darf {@code null} sein
     */
    public ConfigReader(
            ConfigurationSection user, ConfigurationSection defaults, String path, Consumer<String> warnings) {
        this.user = user;
        this.defaults = defaults;
        this.path = path;
        this.warnings = warnings;
    }

    public ConfigReader section(String key) {
        Object raw = user == null ? null : user.get(key);
        if (raw != null && !(raw instanceof ConfigurationSection)) {
            warn(key, "hier werden eingerückte Unterpunkte erwartet");
        }
        return new ConfigReader(
                user == null ? null : user.getConfigurationSection(key),
                defaults == null ? null : defaults.getConfigurationSection(key),
                fullPath(key),
                warnings);
    }

    /** Alle Unterpunkte. Hat der Server den Abschnitt selbst angelegt, zählen nur seine Einträge. */
    public Set<String> keys() {
        if (user != null) {
            return user.getKeys(false);
        }
        return defaults == null ? Set.of() : defaults.getKeys(false);
    }

    public boolean bool(String key) {
        Object raw = userValue(key);
        if (raw instanceof Boolean value) {
            return value;
        }
        if (raw != null) {
            warn(key, "'" + raw + "' ist weder true noch false");
        }
        return defaults != null && defaults.getBoolean(key);
    }

    public int integer(String key, int min, int max) {
        Object raw = userValue(key);
        if (raw instanceof Number number && number.doubleValue() == Math.rint(number.doubleValue())) {
            double value = number.doubleValue();
            if (value >= min && value <= max) {
                return (int) value;
            }
        }
        if (raw != null) {
            warn(key, "'" + raw + "' ist keine ganze Zahl " + range(min, max));
        }
        return Math.clamp(defaults == null ? 0 : defaults.getInt(key), min, max);
    }

    /** Ganze Zahl ab {@code min} ohne Obergrenze. */
    public int integer(String key, int min) {
        return integer(key, min, Integer.MAX_VALUE);
    }

    public double decimal(String key, double min, double max) {
        Object raw = userValue(key);
        if (raw instanceof Number number && number.doubleValue() >= min && number.doubleValue() <= max) {
            return number.doubleValue();
        }
        if (raw != null) {
            warn(key, "'" + raw + "' ist keine Zahl von " + min + " bis " + max);
        }
        return Math.clamp(defaults == null ? 0 : defaults.getDouble(key), min, max);
    }

    public String string(String key) {
        Object raw = userValue(key);
        if (raw != null && !(raw instanceof ConfigurationSection) && !(raw instanceof List<?>)) {
            return raw.toString();
        }
        if (raw != null) {
            warn(key, "hier wird ein Text erwartet");
        }
        return defaults == null ? "" : defaults.getString(key, "");
    }

    /** Liste von Texten. Ein einzelner Text zählt als Liste mit einem Eintrag. */
    public List<String> strings(String key) {
        Object raw = userValue(key);
        if (raw instanceof List<?> list) {
            List<String> result = new ArrayList<>(list.size());
            for (Object entry : list) {
                result.add(entry == null ? "" : entry.toString());
            }
            return List.copyOf(result);
        }
        if (raw != null && !(raw instanceof ConfigurationSection)) {
            return List.of(raw.toString());
        }
        if (raw != null) {
            warn(key, "hier wird eine Liste erwartet");
        }
        return defaults == null ? List.of() : List.copyOf(defaults.getStringList(key));
    }

    public <E extends Enum<E>> E choice(Class<E> type, String key) {
        String value = string(key).trim().toUpperCase(Locale.ROOT);
        E[] constants = type.getEnumConstants();
        for (E constant : constants) {
            if (constant.name().equals(value)) {
                return constant;
            }
        }
        warn(key, "'" + value + "' gibt es nicht. Möglich sind " + Arrays.toString(constants));
        String fallback = defaults == null ? null : defaults.getString(key);
        return fallback == null ? constants[0] : Enum.valueOf(type, fallback.toUpperCase(Locale.ROOT));
    }

    /** Material, das als Gegenstand im Inventar liegen kann (oder AIR). */
    public Material item(String key) {
        String value = string(key).trim();
        Material material = Material.matchMaterial(value);
        if (material != null && (material == Material.AIR || material.isItem())) {
            return material;
        }
        warn(key, "den Gegenstand '" + value + "' gibt es nicht");
        Material fallback = defaults == null ? null : Material.matchMaterial(defaults.getString(key, "AIR"));
        return fallback == null ? Material.AIR : fallback;
    }

    /** Blockliste mit Namen, Platzhaltern (*), Gruppen (#) und Ausnahmen (!). */
    public MaterialSet blocks(String key) {
        return MaterialSet.parse(strings(key), problem -> warn(key, problem));
    }

    public void warn(String key, String problem) {
        warnings.accept("config.yml, Eintrag " + fullPath(key) + ": " + problem);
    }

    private Object userValue(String key) {
        return user == null ? null : user.get(key);
    }

    private String fullPath(String key) {
        if (path.isEmpty() || key.isEmpty()) {
            return path + key;
        }
        return path + "." + key;
    }

    private static String range(int min, int max) {
        return max == Integer.MAX_VALUE ? "ab " + min : "von " + min + " bis " + max;
    }
}
