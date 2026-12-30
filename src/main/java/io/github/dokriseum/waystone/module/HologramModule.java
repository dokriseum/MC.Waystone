package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.api.event.WaystoneChangedEvent;
import io.github.dokriseum.waystone.api.event.WaystoneCreatedEvent;
import io.github.dokriseum.waystone.api.event.WaystoneRemovedEvent;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.core.WaystonePlaceholders;
import io.github.dokriseum.waystone.model.ChunkPos;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;

/**
 * Der schwebende Name über jedem Wegschrein.
 *
 * <p>Die Anzeigen werden nie mit der Welt gespeichert, sondern bei jedem Laden eines Chunks neu
 * erzeugt. So bleibt nichts zurück, wenn der Server abstürzt oder das Plugin entfernt wird.
 */
public final class HologramModule implements WaystoneModule {

    /** Bei Sichtweite 1.0 zeigt Minecraft Anzeigen etwa 64 Blöcke weit. */
    private static final double BLOCKS_PER_VIEW_RANGE = 64;

    @Override
    public String id() {
        return "hologram";
    }

    @Override
    public void enable(ModuleContext context) {
        if (!context.config().bool("enabled")) {
            return;
        }
        Holograms holograms = new Holograms(context);
        context.onDisable(holograms::removeAll);
        context.listen(holograms);
        context.api().registry().all().forEach(waystone -> holograms.update(waystone.id()));
    }

    private static final class Holograms implements Listener {

        private final ModuleContext context;
        private final WaystoneApi api;
        private final List<String> lines;
        private final double height;
        private final boolean showPrivate;
        private final boolean seeThrough;
        private final float viewRange;
        private final Map<UUID, TextDisplay> displays = new HashMap<>();

        private Holograms(ModuleContext context) {
            this.context = context;
            this.api = context.api();
            ConfigReader config = context.config();
            lines = config.strings("lines");
            height = config.decimal("height", 0, 10);
            showPrivate = config.bool("show-private");
            seeThrough = config.bool("see-through");
            viewRange = (float) (config.integer("view-distance", 1, 128) / BLOCKS_PER_VIEW_RANGE);
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onCreated(WaystoneCreatedEvent event) {
            update(event.getWaystone().id());
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onChanged(WaystoneChangedEvent event) {
            update(event.getWaystone().id());
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onRemoved(WaystoneRemovedEvent event) {
            remove(event.getWaystone().id());
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onChunkLoad(ChunkLoadEvent event) {
            ChunkPos chunk = ChunkPos.of(event.getChunk());
            if (!api.registry().inChunk(chunk).isEmpty()) {
                // Während des Ladens darf man noch keine Objekte in den Chunk setzen.
                context.plugin().getServer().getScheduler().runTask(
                        context.plugin(), () -> api.registry().inChunk(chunk)
                        .forEach(waystone -> update(waystone.id())));
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onChunkUnload(ChunkUnloadEvent event) {
            api.registry().inChunk(ChunkPos.of(event.getChunk())).forEach(waystone -> remove(waystone.id()));
        }

        /** Holt sich immer die neueste Fassung, denn Ereignisse können sich überholen. */
        private void update(UUID id) {
            remove(id);
            api.registry().byId(id).ifPresent(this::show);
        }

        private void show(Waystone waystone) {
            if (lines.isEmpty()
                    || !waystone.pos().isLoaded()
                    || !api.access().isReady(waystone)
                    || !waystone.isPublic() && !showPrivate) {
                return;
            }
            waystone.pos().above(height).ifPresent(location -> {
                String text = String.join(
                        "\n", api.messages().format(lines, WaystonePlaceholders.of(waystone, api)));
                displays.put(waystone.id(), location.getWorld().spawn(location, TextDisplay.class, display -> {
                    display.setPersistent(false);
                    display.setText(text);
                    display.setBillboard(Display.Billboard.CENTER);
                    display.setSeeThrough(seeThrough);
                    display.setViewRange(viewRange);
                }));
            });
        }

        private void remove(UUID id) {
            TextDisplay display = displays.remove(id);
            if (display != null) {
                display.remove();
            }
        }

        private void removeAll() {
            displays.values().forEach(TextDisplay::remove);
            displays.clear();
        }
    }
}
