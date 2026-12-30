package io.github.dokriseum.waystone.command;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.core.WaystonePlaceholders;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import org.bukkit.entity.Player;

/** /waystone info */
public final class InfoCommand extends TargetedCommand {

    public InfoCommand(WaystoneApi api) {
        super("info", "info", Permissions.COMMAND_INFO, api);
    }

    @Override
    protected boolean requiresOwnership() {
        return false;
    }

    @Override
    protected void run(Player player, Waystone waystone, List<String> args) {
        api.messages().send(player, "command-info", WaystonePlaceholders.of(waystone, api));
    }
}
