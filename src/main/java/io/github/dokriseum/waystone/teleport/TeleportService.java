package io.github.dokriseum.waystone.teleport;

import io.github.dokriseum.waystone.api.CostType;
import io.github.dokriseum.waystone.api.ExtensionPoint;
import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.api.event.WaystoneTeleportEvent;
import io.github.dokriseum.waystone.api.event.WaystoneTeleportedEvent;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.AccessService;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.core.WaystoneRegistry;
import io.github.dokriseum.waystone.core.WaystoneService;
import io.github.dokriseum.waystone.cost.Cost;
import io.github.dokriseum.waystone.model.BlockPos;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Führt eine Reise durch: Regeln prüfen, Countdown, Platz suchen, bezahlen, teleportieren.
 *
 * <p>Welche Regeln gelten, weiß diese Klasse nicht. Sie fragt alle eingehängten {@link TeleportRule}s.
 */
public final class TeleportService implements Listener {

    /** Etwas Spiel, damit Umschauen und leichtes Rutschen den Countdown nicht abbrechen. */
    private static final double MOVE_TOLERANCE_SQUARED = 0.5 * 0.5;

    private static final class Countdown {
        private final Location start;
        private int secondsLeft;
        private BukkitTask task;

        private Countdown(Location start, int secondsLeft) {
            this.start = start;
            this.secondsLeft = secondsLeft;
        }
    }

    private final Plugin plugin;
    private final WaystoneRegistry registry;
    private final WaystoneService service;
    private final AccessService access;
    private final Messages messages;
    private final ExtensionPoint<TeleportRule> rules;
    private final ExtensionPoint<CostType> costTypes;
    private final Map<UUID, Countdown> countdowns = new HashMap<>();

    private int warmupSeconds;
    private int crossWorldDistance;
    private boolean cancelOnMove;
    private boolean cancelOnDamage;
    private SafeSpotFinder safeSpots;
    private Cost cost;

    public TeleportService(
            Plugin plugin,
            WaystoneRegistry registry,
            WaystoneService service,
            AccessService access,
            Messages messages,
            ExtensionPoint<TeleportRule> rules,
            ExtensionPoint<CostType> costTypes) {
        this.plugin = plugin;
        this.registry = registry;
        this.service = service;
        this.access = access;
        this.messages = messages;
        this.rules = rules;
        this.costTypes = costTypes;
    }

    public void configure(ConfigReader config) {
        cancelAll();
        warmupSeconds = config.integer("warmup-seconds", 0, 3600);
        cancelOnMove = config.bool("cancel-on-move");
        cancelOnDamage = config.bool("cancel-on-damage");
        crossWorldDistance = config.integer("cross-world-distance", 0);
        safeSpots = new SafeSpotFinder(config.section("safe-spot"));
        cost = new Cost(costTypes, config.section("cost"), messages);
    }

    public Cost cost() {
        return cost;
    }

    /**
     * Startet eine Reise. Klappt sie nicht, erfährt die Person den Grund als Nachricht.
     *
     * @param origin Startpunkt oder {@code null} bei einer Reise per Befehl
     */
    public void request(Player player, Waystone origin, Waystone target) {
        if (countdowns.containsKey(player.getUniqueId())) {
            messages.send(player, "teleport-already-waiting");
            return;
        }
        if (check(player, origin, target).isEmpty()) {
            return;
        }
        if (warmupSeconds == 0 || player.hasPermission(Permissions.BYPASS_WARMUP)) {
            travel(player, origin, target);
        } else {
            startCountdown(player, origin, target);
        }
    }

    /** Beschreibt eine mögliche Reise, zum Beispiel für die Anzeige im Menü. */
    public TeleportContext preview(Player player, Waystone origin, Waystone target) {
        BlockPos from = BlockPos.of(player.getLocation().getBlock());
        boolean otherWorld = !from.sameWorld(target.pos());
        double distance = otherWorld ? crossWorldDistance : from.distance(target.pos());
        return new TeleportContext(player, origin, target, otherWorld, distance);
    }

    /** Bricht alle laufenden Countdowns ab. */
    public void cancelAll() {
        countdowns.values().forEach(countdown -> countdown.task.cancel());
        countdowns.clear();
    }

    private void startCountdown(Player player, Waystone origin, Waystone target) {
        Countdown countdown = new Countdown(player.getLocation(), warmupSeconds);
        countdowns.put(player.getUniqueId(), countdown);
        countdown.task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (countdown.secondsLeft == 0) {
                cancel(player);
                travel(player, origin, target);
                return;
            }
            String title = messages.text("teleport-countdown-title", "seconds", countdown.secondsLeft);
            String subtitle = messages.text("teleport-countdown-subtitle", "name", target.name());
            if (!title.isEmpty() || !subtitle.isEmpty()) {
                player.sendTitle(title, subtitle, 0, 25, 5);
            }
            countdown.secondsLeft--;
        }, 0, 20);
    }

    private void travel(Player player, Waystone origin, Waystone target) {
        Optional<TeleportContext> checked = check(player, origin, target);
        if (checked.isEmpty()) {
            return;
        }
        TeleportContext context = checked.get();
        Optional<Location> spot = safeSpots.find(context.target());
        if (spot.isEmpty()) {
            messages.send(player, "teleport-unsafe", "name", context.target().name());
            return;
        }
        WaystoneTeleportEvent event = new WaystoneTeleportEvent(context.target(), player, origin, spot.get());
        plugin.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        List<TeleportRule> applied = new ArrayList<>(rules.all());
        // Vor der Reise bezahlen: Manche Plugins tauschen beim Weltwechsel das Inventar aus.
        applied.forEach(rule -> rule.apply(context));
        Location from = player.getLocation();
        // Reitende und Tragende kann Minecraft nicht teleportieren.
        player.leaveVehicle();
        player.eject();
        if (!player.teleport(event.getDestination(), PlayerTeleportEvent.TeleportCause.PLUGIN)) {
            applied.reversed().forEach(rule -> rule.revert(context));
            messages.send(player, "teleport-failed");
            return;
        }
        player.setFallDistance(0);
        messages.send(player, "teleported", "name", context.target().name());
        plugin.getServer().getPluginManager().callEvent(
                new WaystoneTeleportedEvent(context.target(), player, from, player.getLocation()));
    }

    /** Prüft alles und meldet das erste Problem. Leer heißt: Die Reise geht nicht. */
    private Optional<TeleportContext> check(Player player, Waystone origin, Waystone target) {
        if (!player.isOnline() || player.isDead()) {
            return Optional.empty();
        }
        Optional<Waystone> current = registry.byId(target.id());
        if (current.isEmpty() || origin != null && !service.verify(origin)) {
            messages.send(player, "teleport-gone");
            return Optional.empty();
        }
        if (!access.canUse(player, current.get())) {
            messages.send(player, "teleport-no-access");
            return Optional.empty();
        }
        TeleportContext context = preview(player, origin, current.get());
        for (TeleportRule rule : rules.all()) {
            Optional<String> problem = rule.problem(context);
            if (problem.isPresent()) {
                if (!problem.get().isEmpty()) {
                    player.sendMessage(problem.get());
                }
                return Optional.empty();
            }
        }
        // Zum Schluss, weil dafür der Chunk am Ziel geladen werden muss.
        if (!service.verify(current.get())) {
            messages.send(player, "teleport-gone");
            return Optional.empty();
        }
        // Dabei kann aufgefallen sein, dass am Ziel das Schild fehlt.
        if (!registry.byId(target.id()).map(access::isReady).orElse(false)) {
            messages.send(player, "teleport-no-access");
            return Optional.empty();
        }
        return Optional.of(context);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Countdown countdown = countdowns.get(event.getPlayer().getUniqueId());
        if (countdown == null || !cancelOnMove || event.getTo() == null) {
            return;
        }
        boolean sameWorld = countdown.start.getWorld().equals(event.getTo().getWorld());
        if (!sameWorld || countdown.start.distanceSquared(event.getTo()) > MOVE_TOLERANCE_SQUARED) {
            abort(event.getPlayer(), "teleport-cancelled-move");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (cancelOnDamage
                && event.getEntity() instanceof Player player
                && countdowns.containsKey(player.getUniqueId())) {
            abort(player, "teleport-cancelled-damage");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancel(event.getPlayer());
    }

    private void abort(Player player, String reason) {
        cancel(player);
        player.resetTitle();
        messages.send(player, reason);
    }

    private void cancel(Player player) {
        Countdown countdown = countdowns.remove(player.getUniqueId());
        if (countdown != null) {
            countdown.task.cancel();
        }
    }
}
