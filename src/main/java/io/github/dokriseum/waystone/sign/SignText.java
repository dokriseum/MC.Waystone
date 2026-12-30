package io.github.dokriseum.waystone.sign;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.config.Text;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.WaystonePlaceholders;
import io.github.dokriseum.waystone.model.Scope;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Übersetzt zwischen einem Wegschrein und den vier Zeilen seines Schildes.
 *
 * <p>Zeile 1 ist immer nur der Name und Zeile 2 nur die Reichweite. So kann man das Schild im
 * Schild-Editor von Minecraft wieder öffnen, ändern und erneut einlesen.
 */
public final class SignText {

    static final int NAME_LINE = 0;
    static final int SCOPE_LINE = 1;
    private static final int LINES = 4;

    private final WaystoneApi api;
    private final SignSettings settings;

    public SignText(WaystoneApi api, SignSettings settings) {
        this.api = api;
        this.settings = settings;
    }

    public String[] render(Waystone waystone) {
        Map<String, String> values = WaystonePlaceholders.of(waystone, api);
        String[] lines = new String[LINES];
        lines[NAME_LINE] = Text.color(settings.nameColor()) + waystone.name();
        lines[SCOPE_LINE] = WaystonePlaceholders.scope(waystone.scope(), api.messages());
        List<String> extra = settings.extraLines();
        for (int line = SCOPE_LINE + 1; line < LINES; line++) {
            int index = line - SCOPE_LINE - 1;
            lines[line] = index < extra.size() ? api.messages().format(extra.get(index), values) : "";
        }
        return lines;
    }

    /** @return leer, wenn die Zeile weder global noch lokal bedeutet */
    public Optional<Scope> readScope(String line) {
        String word = word(line);
        for (Scope scope : Scope.values()) {
            List<String> words = scope == Scope.GLOBAL ? settings.globalWords() : settings.localWords();
            String shown = WaystonePlaceholders.scope(scope, api.messages());
            if (!word.isEmpty()
                    && (word.equals(word(shown)) || words.stream().anyMatch(known -> word.equals(word(known))))) {
                return Optional.of(scope);
            }
        }
        return Optional.empty();
    }

    /** Ob in der Namenszeile noch der alte Name steht. Farben gehen im Schild-Editor verloren. */
    public boolean showsName(String line, Waystone waystone) {
        return Text.sanitize(line).equals(Text.sanitize(waystone.name()));
    }

    private static String word(String text) {
        return NamePolicy.key(Text.sanitize(Text.color(text)));
    }
}
