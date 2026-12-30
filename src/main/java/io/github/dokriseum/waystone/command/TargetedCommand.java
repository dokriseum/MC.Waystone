package io.github.dokriseum.waystone.command;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import java.util.Optional;
import org.bukkit.FluidCollisionMode;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Ein Unterbefehl für den eigenen Wegschrein, den man gerade anschaut. */
public abstract class TargetedCommand extends PlayerCommand {

    private static final int REACH = 6;

    protected TargetedCommand(String name, String usage, WaystoneApi api) {
        super(name, usage, api);
    }

    @Override
    protected final void run(Player player, List<String> args) {
        Block block = player.getTargetBlockExact(REACH, FluidCollisionMode.NEVER);
        Optional<Waystone> waystone = Optional.ofNullable(block).flatMap(api.registry()::at);
        if (waystone.isEmpty()) {
            api.messages().send(player, "command-look-at");
        } else if (requiresOwnership() && !api.access().canManage(player, waystone.get())) {
            api.messages().send(player, "protected", "owner", waystone.get().ownerName());
        } else {
            run(player, waystone.get(), args);
        }
    }

    /** Ob der Wegschrein der Person gehören muss. */
    protected boolean requiresOwnership() {
        return true;
    }

    protected abstract void run(Player player, Waystone waystone, List<String> args);
}
