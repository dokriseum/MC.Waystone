package io.github.dokriseum.waystone.api;

import java.util.List;
import org.bukkit.command.CommandSender;

/** Ein Unterbefehl von /waystone. Die Beschreibung steht in der config.yml unter help-NAME. */
public interface SubCommand {

    String name();

    /** Name samt Angaben für die Hilfe, zum Beispiel {@code "rename <Name>"}. */
    default String usage() {
        return name();
    }

    /** Nötiges Recht oder {@code null}, wenn alle den Befehl benutzen dürfen. */
    default String permission() {
        return null;
    }

    /** @param args alles, was nach dem Namen des Unterbefehls kommt */
    void run(CommandSender sender, List<String> args);

    /** Vorschläge für das letzte Wort in {@code args}. */
    default List<String> complete(CommandSender sender, List<String> args) {
        return List.of();
    }
}
