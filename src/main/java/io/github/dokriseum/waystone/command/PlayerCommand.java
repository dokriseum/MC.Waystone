package io.github.dokriseum.waystone.command;

import io.github.dokriseum.waystone.api.SubCommand;
import io.github.dokriseum.waystone.api.WaystoneApi;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Ein Unterbefehl, der nur im Spiel geht. */
public abstract class PlayerCommand implements SubCommand {

    protected final WaystoneApi api;
    private final String name;
    private final String usage;

    protected PlayerCommand(String name, String usage, WaystoneApi api) {
        this.name = name;
        this.usage = usage;
        this.api = api;
    }

    @Override
    public final String name() {
        return name;
    }

    @Override
    public final String usage() {
        return usage;
    }

    @Override
    public final void run(CommandSender sender, List<String> args) {
        if (sender instanceof Player player) {
            run(player, args);
        } else {
            api.messages().send(sender, "command-players-only");
        }
    }

    protected abstract void run(Player player, List<String> args);
}
