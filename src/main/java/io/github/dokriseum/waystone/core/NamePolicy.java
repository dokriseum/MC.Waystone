package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.config.Text;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.command.CommandSender;

/** Regeln für die Namen der Wegschreine, Abschnitt {@code naming}. */
public final class NamePolicy {

    private static final String COLOR_PERMISSION = "waystone.name.colors";

    private final WaystoneRegistry registry;
    private final Messages messages;
    private String defaultName = "Wegschrein {number}";
    private boolean useItemName = true;
    private boolean unique = true;
    private int maxLength = 32;

    public NamePolicy(WaystoneRegistry registry, Messages messages) {
        this.registry = registry;
        this.messages = messages;
    }

    public void configure(ConfigReader config) {
        defaultName = config.string("default-name");
        useItemName = config.bool("use-item-name");
        unique = config.bool("unique");
        maxLength = config.integer("max-length", 1, 64);
    }

    /** Ergebnis einer Prüfung: entweder ein gültiger Name oder eine fertige Fehlermeldung. */
    public record Result(String name, String problem) {
        public boolean isValid() {
            return problem == null;
        }
    }

    /**
     * Prüft einen Wunschnamen.
     *
     * @param current Wegschrein, der umbenannt wird und dessen eigener Name nicht als vergeben zählt
     */
    public Result check(CommandSender author, String wish, Waystone current) {
        String cleaned = Text.sanitize(wish);
        String name = author.hasPermission(COLOR_PERMISSION) ? Text.color(cleaned) : cleaned;
        if (Text.plain(name).isBlank()) {
            return new Result(null, messages.text("rename-empty"));
        }
        if (length(name) > maxLength) {
            return new Result(null, messages.text("rename-too-long", "max", maxLength));
        }
        if (unique && takenNames(current == null ? null : current.id()).contains(key(name))) {
            return new Result(null, messages.text("rename-taken", "name", name));
        }
        return new Result(name, null);
    }

    /**
     * Name für einen neuen Wegschrein.
     *
     * @param itemName Name aus dem Amboss oder {@code null}
     */
    public String forNew(CommandSender author, String authorName, String itemName) {
        Set<String> taken = takenNames(null);
        if (useItemName && itemName != null) {
            String cleaned = Text.sanitize(itemName);
            String name = author.hasPermission(COLOR_PERMISSION) ? Text.color(cleaned) : cleaned;
            if (!Text.plain(name).isBlank() && length(name) <= maxLength) {
                return unique ? numbered(name, taken) : name;
            }
        }
        if (!defaultName.contains("{number}")) {
            String name = fromTemplate(authorName, 1);
            return unique ? numbered(name, taken) : name;
        }
        int number = 1;
        while (taken.contains(key(fromTemplate(authorName, number)))) {
            number++;
        }
        return fromTemplate(authorName, number);
    }

    /** Vergleichsform eines Namens: ohne Farben und Groß- und Kleinschreibung. */
    public static String key(String name) {
        return Text.plain(name).toLowerCase(Locale.ROOT);
    }

    private String fromTemplate(String authorName, int number) {
        return messages.format(defaultName, "number", number, "owner", authorName);
    }

    private static String numbered(String name, Set<String> taken) {
        String candidate = name;
        for (int number = 2; taken.contains(key(candidate)); number++) {
            candidate = name + " " + number;
        }
        return candidate;
    }

    private Set<String> takenNames(UUID except) {
        return registry.all().stream()
                .filter(waystone -> !waystone.id().equals(except))
                .map(waystone -> key(waystone.name()))
                .collect(Collectors.toSet());
    }

    private static int length(String name) {
        String plain = Text.plain(name);
        return plain.codePointCount(0, plain.length());
    }
}
