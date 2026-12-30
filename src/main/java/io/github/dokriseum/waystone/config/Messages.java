package io.github.dokriseum.waystone.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.command.CommandSender;

/** Alle Texte aus dem Abschnitt {@code messages}. */
public final class Messages {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-z_]+)}");

    private ConfigReader config = new ConfigReader(null, null, "messages", problem -> {});

    public void configure(ConfigReader messagesSection) {
        this.config = messagesSection;
    }

    /** Schickt eine Meldung. Leere Texte werden nicht verschickt. */
    public void send(CommandSender receiver, String key, Object... placeholders) {
        send(receiver, key, toMap(placeholders));
    }

    public void send(CommandSender receiver, String key, Map<String, String> values) {
        String text = format(config.string(key), values);
        if (!text.isEmpty()) {
            receiver.sendMessage(text);
        }
    }

    /**
     * Der fertige Text zu einem Schlüssel.
     *
     * @param placeholders abwechselnd Name und Wert, zum Beispiel {@code "name", "Zuhause"}
     */
    public String text(String key, Object... placeholders) {
        return format(config.string(key), placeholders);
    }

    /** Setzt Farben und Platzhalter in eine beliebige Vorlage ein. */
    public String format(String template, Object... placeholders) {
        return format(template, toMap(placeholders));
    }

    public List<String> format(List<String> templates, Map<String, String> values) {
        return templates.stream().map(line -> format(line, values)).toList();
    }

    /**
     * Erst Farben, dann Platzhalter: So kann niemand über einen Namen Farben oder weitere Platzhalter
     * einschleusen.
     */
    public String format(String template, Map<String, String> values) {
        Matcher matcher = PLACEHOLDER.matcher(Text.color(template));
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String value = values.get(name);
            if (value == null && name.equals("prefix")) {
                value = Text.color(config.string("prefix"));
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(value == null ? matcher.group() : value));
        }
        return matcher.appendTail(result).toString();
    }

    private static Map<String, String> toMap(Object... placeholders) {
        if (placeholders.length % 2 != 0) {
            throw new IllegalArgumentException("Platzhalter brauchen immer Name und Wert");
        }
        Map<String, String> values = new HashMap<>();
        for (int i = 0; i < placeholders.length; i += 2) {
            values.put(placeholders[i].toString(), String.valueOf(placeholders[i + 1]));
        }
        return values;
    }
}
