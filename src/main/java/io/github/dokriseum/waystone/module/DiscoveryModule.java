package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.api.event.WaystoneRemovedEvent;
import io.github.dokriseum.waystone.core.DelayedSave;
import io.github.dokriseum.waystone.model.Waystone;
import io.github.dokriseum.waystone.storage.YamlFile;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Ziele erscheinen erst nach einem Besuch vor Ort. Führt dafür die Datei discoveries.yml. */
public final class DiscoveryModule implements WaystoneModule {

    @Override
    public String id() {
        return "discovery";
    }

    @Override
    public void enable(ModuleContext context) {
        if (!context.config().bool("enabled")) {
            return;
        }
        WaystoneApi api = context.api();
        Discoveries discoveries = new Discoveries(context);
        context.onDisable(discoveries::close);
        context.listen(discoveries);
        context.extend(api.accessFilters(), 200, discoveries::knows);
        context.extend(api.interactionHandlers(), InteractionOrder.DISCOVERY, (player, waystone, item) -> {
            if (!discoveries.knows(player, waystone)) {
                discoveries.add(player, waystone);
                api.messages().send(player, "discovered", "name", waystone.name());
            }
            return false;
        });
    }

    private static final class Discoveries implements Listener {

        private static final String ROOT = "players";

        private final Map<UUID, Set<UUID>> known = new HashMap<>();
        private final YamlFile file;
        private final DelayedSave saver;

        private Discoveries(ModuleContext context) {
            file = new YamlFile(
                    context.plugin().getDataFolder().toPath().resolve("discoveries.yml"),
                    context.plugin().getLogger());
            saver = new DelayedSave(context.plugin(), this::save);
            try {
                load(file.read());
            } catch (IOException | IllegalArgumentException e) {
                // Nicht mit leeren Daten weitermachen, sonst wäre die Datei nach dem Speichern leer.
                file.close();
                throw new IllegalStateException("discoveries.yml ist unlesbar: " + e.getMessage(), e);
            }
        }

        boolean knows(Player player, Waystone waystone) {
            return waystone.isOwner(player.getUniqueId())
                    || known.getOrDefault(player.getUniqueId(), Set.of()).contains(waystone.id());
        }

        void add(Player player, Waystone waystone) {
            known.computeIfAbsent(player.getUniqueId(), id -> new HashSet<>()).add(waystone.id());
            saver.request();
        }

        @EventHandler
        public void onRemoved(WaystoneRemovedEvent event) {
            boolean changed = false;
            for (Set<UUID> waystones : known.values()) {
                changed |= waystones.remove(event.getWaystone().id());
            }
            if (changed) {
                saver.request();
            }
        }

        private void load(YamlConfiguration yaml) {
            ConfigurationSection players = yaml.getConfigurationSection(ROOT);
            if (players == null) {
                return;
            }
            for (String player : players.getKeys(false)) {
                Set<UUID> waystones = new HashSet<>();
                players.getStringList(player).forEach(id -> waystones.add(UUID.fromString(id)));
                known.put(UUID.fromString(player), waystones);
            }
        }

        private void save() {
            YamlConfiguration yaml = new YamlConfiguration();
            known.forEach((player, waystones) -> {
                List<String> ids = waystones.stream().map(UUID::toString).sorted().toList();
                if (!ids.isEmpty()) {
                    yaml.set(ROOT + "." + player, ids);
                }
            });
            file.write(yaml);
        }

        private void close() {
            saver.flush();
            file.close();
        }
    }
}
