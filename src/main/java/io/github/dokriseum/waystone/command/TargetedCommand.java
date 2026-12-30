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

    private final String permission;

    /** @param permission nötiges Recht. Für fremde Wegschreine gilt zusätzlich die Endung .others. */
    protected TargetedCommand(String name, String usage, String permission, WaystoneApi api) {
        super(name, usage, api);
        this.permission = permission;
    }

    @Override
    public final String permission() {
        return permission;
    }

    @Override
    protected final void run(Player player, List<String> args) {
        Block block = player.getTargetBlockExact(REACH, FluidCollisionMode.NEVER);
        Optional<Waystone> waystone = Optional.ofNullable(block).flatMap(
                target -> api.registry().at(target).or(() -> api.registry().bySign(target)));
        if (waystone.isEmpty()) {
            api.messages().send(player, "command-look-at");
        } else if (requiresOwnership() && !api.access().may(player, permission, waystone.get())) {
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
