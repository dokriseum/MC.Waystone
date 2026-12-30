package io.github.dokriseum.waystone.command;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.config.Text;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import java.util.Optional;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** /waystone tp: Reisen ohne eigenen Startpunkt. */
public final class TeleportCommand extends PlayerCommand {

    public TeleportCommand(WaystoneApi api) {
        super("tp", "tp <Name>", api);
    }

    @Override
    public String permission() {
        return Permissions.COMMAND_TELEPORT;
    }

    @Override
    protected void run(Player player, List<String> args) {
        if (args.isEmpty()) {
            api.messages().send(player, "command-name-missing");
            return;
        }
        String name = String.join(" ", args);
        Optional<Waystone> target = api.access().usableBy(player).stream()
                .filter(waystone -> NamePolicy.key(waystone.name()).equals(NamePolicy.key(name)))
                .findFirst();
        if (target.isPresent()) {
            api.teleports().request(player, null, target.get());
        } else {
            api.messages().send(player, "command-not-found", "name", Text.sanitize(name));
        }
    }

    /** Minecraft ersetzt nur das letzte Wort. Bei "Wegschrein 1" zählt deshalb nur der Rest des Namens. */
    @Override
    public List<String> complete(CommandSender sender, List<String> args) {
        String typed = NamePolicy.key(String.join(" ", args));
        int wordStart = typed.lastIndexOf(' ') + 1;
        return api.access().usableBy(sender).stream()
                .map(waystone -> Text.plain(waystone.name()))
                .filter(name -> NamePolicy.key(name).startsWith(typed))
                .map(name -> name.substring(wordStart))
                .sorted()
                .toList();
    }
}
