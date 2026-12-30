package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.core.PistonReach;
import java.util.Collection;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;

/** Verhindert, dass ein Wegschrein zerstört wird. Jede Gefahr ist ein eigener kleiner Listener. */
public final class ProtectionModule implements WaystoneModule {

    @Override
    public String id() {
        return "protection";
    }

    @Override
    public void enable(ModuleContext context) {
        ConfigReader config = context.config();
        if (!config.bool("enabled")) {
            return;
        }
        Guard guard = new Guard(context.api());
        listenIf(context, "players", new Players(guard));
        listenIf(context, "explosions", new Explosions(guard));
        listenIf(context, "pistons", new Pistons(guard));
        listenIf(context, "liquids", new Liquids(guard));
        listenIf(context, "fire", new Fire(guard));
        listenIf(context, "mobs", new Mobs(guard));
    }

    private static void listenIf(ModuleContext context, String key, Listener listener) {
        if (context.config().bool(key)) {
            context.listen(listener);
        }
    }

    private record Guard(WaystoneApi api) {

        boolean isWaystone(Block block) {
            return api.registry().dependingOn(block).isPresent();
        }

        void cancelIfAnyIsWaystone(Cancellable event, Collection<Block> blocks) {
            if (blocks.stream().anyMatch(this::isWaystone)) {
                event.setCancelled(true);
            }
        }

        void cancelUnlessAllowed(Cancellable event, Player player, Block block) {
            api.registry().dependingOn(block)
                    .filter(waystone -> !api.access().may(player, Permissions.BREAK, waystone))
                    .ifPresent(waystone -> {
                        event.setCancelled(true);
                        api.messages().send(
                                player,
                                api.access().refusalKey(player, Permissions.BREAK),
                                "owner",
                                waystone.ownerName());
                    });
        }
    }

    private record Players(Guard guard) implements Listener {

        @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
        public void onBreak(BlockBreakEvent event) {
            guard.cancelUnlessAllowed(event, event.getPlayer(), event.getBlock());
        }

        @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
        public void onBucket(PlayerBucketEmptyEvent event) {
            guard.cancelUnlessAllowed(event, event.getPlayer(), event.getBlock());
        }
    }

    private record Explosions(Guard guard) implements Listener {

        @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
        public void onExplode(EntityExplodeEvent event) {
            event.blockList().removeIf(guard::isWaystone);
        }

        @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
        public void onExplode(BlockExplodeEvent event) {
            event.blockList().removeIf(guard::isWaystone);
        }
    }

    private record Pistons(Guard guard) implements Listener {

        @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
        public void onExtend(BlockPistonExtendEvent event) {
            guard.cancelIfAnyIsWaystone(
                    event, PistonReach.of(event.getBlock(), event.getBlocks(), event.getDirection()));
        }

        @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
        public void onRetract(BlockPistonRetractEvent event) {
            guard.cancelIfAnyIsWaystone(
                    event, PistonReach.of(event.getBlock(), event.getBlocks(), event.getDirection()));
        }
    }

    private record Liquids(Guard guard) implements Listener {

        @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
        public void onFlow(BlockFromToEvent event) {
            guard.cancelIfAnyIsWaystone(event, List.of(event.getToBlock()));
        }
    }

    private record Fire(Guard guard) implements Listener {

        @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
        public void onBurn(BlockBurnEvent event) {
            guard.cancelIfAnyIsWaystone(event, List.of(event.getBlock()));
        }
    }

    private record Mobs(Guard guard) implements Listener {

        @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
        public void onChange(EntityChangeBlockEvent event) {
            if (!(event.getEntity() instanceof Player)) {
                guard.cancelIfAnyIsWaystone(event, List.of(event.getBlock()));
            }
        }
    }
}
