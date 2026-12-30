package io.github.dokriseum.waystone.command;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.event.RemovalCause;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import org.bukkit.entity.Player;

/** /waystone remove: Die Blöcke bleiben stehen, sind aber kein Wegschrein mehr. */
public final class RemoveCommand extends TargetedCommand {

    public RemoveCommand(WaystoneApi api) {
        super("remove", "remove", Permissions.BREAK, api);
    }

    @Override
    protected void run(Player player, Waystone waystone, List<String> args) {
        api.waystones().remove(waystone, RemovalCause.COMMAND, player);
    }
}
