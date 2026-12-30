package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.api.event.RemovalCause;
import io.github.dokriseum.waystone.model.ChunkPos;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.Collection;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.plugin.Plugin;

/**
 * Merkt, wenn die Blöcke eines Wegschreins verschwinden.
 *
 * <p>Verboten wird hier nichts, das macht das Modul {@code protection}. Was dieser Listener nicht
 * mitbekommt (zum Beispiel /setblock), fällt spätestens beim nächsten Laden des Chunks oder bei der
 * nächsten Reise auf.
 */
public final class IntegrityListener implements Listener {

    private final Plugin plugin;
    private final WaystoneRegistry registry;
    private final WaystoneService service;

    public IntegrityListener(Plugin plugin, WaystoneRegistry registry, WaystoneService service) {
        this.plugin = plugin;
        this.registry = registry;
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        registry.at(event.getBlock())
                .ifPresentOrElse(
                        waystone -> service.remove(waystone, RemovalCause.BROKEN, event.getPlayer()),
                        () -> verifySoon(List.of(event.getBlock())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        verifySoon(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplode(BlockExplodeEvent event) {
        verifySoon(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        verifySoon(PistonReach.of(event.getBlock(), event.getBlocks(), event.getDirection()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        verifySoon(PistonReach.of(event.getBlock(), event.getBlocks(), event.getDirection()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLiquid(BlockFromToEvent event) {
        verifySoon(List.of(event.getToBlock()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucket(PlayerBucketEmptyEvent event) {
        verifySoon(List.of(event.getBlock()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        verifySoon(List.of(event.getBlock()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFade(BlockFadeEvent event) {
        verifySoon(List.of(event.getBlock()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityChange(EntityChangeBlockEvent event) {
        verifySoon(List.of(event.getBlock()));
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        verifyNextTick(registry.inChunk(ChunkPos.of(event.getChunk())));
    }

    private void verifySoon(Collection<Block> blocks) {
        verifyNextTick(blocks.stream()
                .flatMap(block -> registry.dependingOn(block).stream())
                .distinct()
                .toList());
    }

    /** Erst im nächsten Tick stehen die Blöcke so da, wie sie nach dem Ereignis aussehen. */
    private void verifyNextTick(List<Waystone> waystones) {
        if (waystones.isEmpty()) {
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> waystones.stream()
                .filter(waystone -> waystone.pos().isLoaded())
                .forEach(service::verify));
    }
}
