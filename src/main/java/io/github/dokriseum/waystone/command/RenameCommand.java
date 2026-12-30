package io.github.dokriseum.waystone.command;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import org.bukkit.entity.Player;

/** /waystone rename */
public final class RenameCommand extends TargetedCommand {

    public RenameCommand(WaystoneApi api) {
        super("rename", "rename <Name>", Permissions.RENAME, api);
    }

    @Override
    protected void run(Player player, Waystone waystone, List<String> args) {
        if (args.isEmpty()) {
            api.messages().send(player, "command-name-missing");
            return;
        }
        NamePolicy.Result result = api.names().check(player, String.join(" ", args), waystone);
        if (result.isValid()) {
            api.waystones().update(waystone.id(), current -> current.withName(result.name()));
            api.messages().send(player, "renamed", "old", waystone.name(), "name", result.name());
        } else if (!result.problem().isEmpty()) {
            player.sendMessage(result.problem());
        }
    }
}
