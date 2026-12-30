package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.api.event.WaystoneRemovedEvent;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.cost.Cost;
import io.github.dokriseum.waystone.model.BlockPos;
import io.github.dokriseum.waystone.model.Scope;
import io.github.dokriseum.waystone.model.Visibility;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Macht aus zwei passenden Blöcken einen Wegschrein. */
public final class CreationModule implements WaystoneModule {

    @Override
    public String id() {
        return "creation";
    }

    @Override
    public void enable(ModuleContext context) {
        context.listen(new RemovalNotice(context.api().messages()));
        if (context.config().bool("enabled")) {
            context.listen(new Builder(context));
        }
    }

    /** Sagt Bescheid, wenn jemand einen Wegschrein selbst abbaut oder ausschaltet. */
    private record RemovalNotice(Messages messages) implements Listener {

        @EventHandler
        public void onRemoved(WaystoneRemovedEvent event) {
            if (event.getPlayer() != null) {
                messages.send(event.getPlayer(), "removed", "name", event.getWaystone().name());
            }
        }
    }

    private static final class Builder implements Listener {

        private final ModuleContext context;
        private final WaystoneApi api;
        private final Messages messages;
        private final boolean requireSneaking;
        private final List<String> blockedWorlds;
        private final int minDistance;
        private final Visibility defaultVisibility;
        private final Scope defaultScope;
        private final int defaultLimit;
        private final Map<String, Integer> groupLimits = new HashMap<>();
        private final Cost cost;

        private Builder(ModuleContext context) {
            this.context = context;
            this.api = context.api();
            this.messages = api.messages();
            ConfigReader config = context.config();
            requireSneaking = config.bool("require-sneaking");
            blockedWorlds = config.strings("blocked-worlds");
            minDistance = config.integer("min-distance", 0);
            defaultVisibility = config.choice(Visibility.class, "default-visibility");
            defaultScope = config.choice(Scope.class, "default-scope");
            ConfigReader limits = config.section("limits");
            defaultLimit = limits.integer("default", 0);
            ConfigReader groups = limits.section("groups");
            groups.keys().forEach(group -> groupLimits.put(group, groups.integer(group, 0)));
            cost = new Cost(api.costTypes(), config.section("cost"), messages);
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onPlace(BlockPlaceEvent event) {
            Block activator = event.getBlockPlaced();
            Player player = event.getPlayer();
            if (!event.canBuild()
                    || requireSneaking && !player.isSneaking()
                    || !matches(activator)) {
                return;
            }
            String itemName = displayName(event.getItemInHand());
            // Einen Tick warten: Erst dann steht der Block wirklich und das Inventar ist abgerechnet.
            context.plugin().getServer().getScheduler().runTask(context.plugin(), () -> {
                if (player.isOnline() && matches(activator)) {
                    build(player, activator, itemName);
                }
            });
        }

        private void build(Player player, Block activator, String itemName) {
            Block base = activator.getRelative(0, -1, 0);
            if (api.registry().at(base).isPresent() || api.registry().at(activator).isPresent()) {
                return;
            }
            Optional<String> problem = problem(player, base);
            if (problem.isPresent()) {
                if (!problem.get().isEmpty()) {
                    player.sendMessage(problem.get());
                }
                return;
            }
            Waystone waystone = new Waystone(
                    UUID.randomUUID(),
                    api.names().forNew(player, player.getName(), itemName),
                    player.getUniqueId(),
                    player.getName(),
                    BlockPos.of(base),
                    base.getWorld().getName(),
                    base.getType(),
                    activator.getType(),
                    defaultVisibility,
                    defaultScope,
                    null,
                    System.currentTimeMillis());
            api.waystones().create(player, waystone).ifPresent(created -> {
                cost.take(player, 0);
                // Fehlt noch das Schild, meldet sich das Modul "sign" selbst.
                if (created.equals(api.registry().byId(created.id()).orElse(null)) && api.access().isReady(created)) {
                    messages.send(player, "created", "name", created.name());
                }
            });
        }

        private Optional<String> problem(Player player, Block base) {
            if (!player.hasPermission(Permissions.CREATE)) {
                return Optional.of(messages.text("create-no-permission"));
            }
            if (blockedWorlds.contains(base.getWorld().getName())) {
                return Optional.of(messages.text("create-blocked-world"));
            }
            int limit = limitOf(player);
            if (limit > 0 && api.registry().ownedBy(player.getUniqueId()).size() >= limit) {
                return Optional.of(messages.text("create-limit", "limit", limit));
            }
            BlockPos pos = BlockPos.of(base);
            Optional<Waystone> tooClose = api.registry().all().stream()
                    .filter(other -> other.pos().sameWorld(pos) && other.pos().distance(pos) < minDistance)
                    .findFirst();
            if (tooClose.isPresent()) {
                return Optional.of(messages.text(
                        "create-too-close", "name", tooClose.get().name(), "distance", minDistance));
            }
            if (!cost.canAfford(player, 0)) {
                return Optional.of(messages.text("create-cost", "cost", cost.describe(0)));
            }
            return Optional.empty();
        }

        /** @return 0, wenn es keine Grenze gibt */
        private int limitOf(Player player) {
            if (player.hasPermission(Permissions.BYPASS_LIMIT)) {
                return 0;
            }
            List<Integer> own = groupLimits.entrySet().stream()
                    .filter(group -> player.hasPermission(Permissions.LIMIT_PREFIX + group.getKey()))
                    .map(Map.Entry::getValue)
                    .toList();
            if (own.isEmpty()) {
                return defaultLimit;
            }
            return own.contains(0) ? 0 : own.stream().mapToInt(Integer::intValue).max().orElseThrow();
        }

        private boolean matches(Block activator) {
            Material base = activator.getRelative(0, -1, 0).getType();
            return api.blueprints().matches(base, activator.getType());
        }

        private static String displayName(ItemStack item) {
            ItemMeta meta = item.getItemMeta();
            return meta != null && meta.hasDisplayName() ? meta.getDisplayName() : null;
        }
    }
}
