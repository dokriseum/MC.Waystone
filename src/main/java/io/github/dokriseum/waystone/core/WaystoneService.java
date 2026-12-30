package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.api.event.RemovalCause;
import io.github.dokriseum.waystone.api.event.WaystoneChangedEvent;
import io.github.dokriseum.waystone.api.event.WaystoneCreateEvent;
import io.github.dokriseum.waystone.api.event.WaystoneCreatedEvent;
import io.github.dokriseum.waystone.api.event.WaystoneRemovedEvent;
import io.github.dokriseum.waystone.model.Visibility;
import io.github.dokriseum.waystone.model.Waystone;
import io.github.dokriseum.waystone.structure.Blueprints;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.plugin.Plugin;

/** Die einzige Stelle, die Wegschreine anlegt, ändert und entfernt. */
public final class WaystoneService {

    private final Plugin plugin;
    private final WaystoneRegistry registry;
    private final Blueprints blueprints;
    private final Runnable onChange;

    /** @param onChange wird nach jeder Änderung aufgerufen, damit gespeichert wird */
    public WaystoneService(Plugin plugin, WaystoneRegistry registry, Blueprints blueprints, Runnable onChange) {
        this.plugin = plugin;
        this.registry = registry;
        this.blueprints = blueprints;
        this.onChange = onChange;
    }

    /**
     * Legt einen Wegschrein an.
     *
     * @return leer, wenn ein anderes Plugin das Bauen abgebrochen hat
     */
    public Optional<Waystone> create(Player player, Waystone waystone) {
        WaystoneCreateEvent event = new WaystoneCreateEvent(waystone, player);
        call(event);
        if (event.isCancelled()) {
            return Optional.empty();
        }
        registry.put(waystone);
        onChange.run();
        call(new WaystoneCreatedEvent(waystone, player));
        return Optional.of(waystone);
    }

    /** @param player wer ihn entfernt, oder {@code null} */
    public void remove(Waystone waystone, RemovalCause cause, Player player) {
        Optional<Waystone> current = registry.byId(waystone.id());
        if (current.isEmpty()) {
            return;
        }
        registry.remove(current.get());
        onChange.run();
        call(new WaystoneRemovedEvent(current.get(), cause, player));
    }

    /** Der Name muss vorher durch {@link NamePolicy#check} gelaufen sein. */
    public Waystone rename(Waystone waystone, String name) {
        return change(waystone, waystone.withName(name));
    }

    public Waystone setVisibility(Waystone waystone, Visibility visibility) {
        return change(waystone, waystone.withVisibility(visibility));
    }

    /**
     * Prüft, ob die Blöcke noch stehen, und entfernt den Wegschrein sonst. Lädt den Chunk, falls nötig.
     *
     * @return {@code true}, wenn der Wegschrein benutzbar ist
     */
    public boolean verify(Waystone waystone) {
        if (registry.byId(waystone.id()).isEmpty()) {
            return false;
        }
        Optional<Block> base = waystone.pos().block();
        if (base.isEmpty()) {
            return false;
        }
        Material lower = base.get().getType();
        Material upper = base.get().getRelative(0, 1, 0).getType();
        // Auch die Blöcke vom Bautag zählen: Ein geänderter Bauplan soll nichts zerstören.
        if (lower == waystone.base() && upper == waystone.activator() || blueprints.matches(lower, upper)) {
            return true;
        }
        remove(waystone, RemovalCause.DESTROYED, null);
        return false;
    }

    private Waystone change(Waystone previous, Waystone updated) {
        if (previous.equals(updated) || registry.byId(previous.id()).isEmpty()) {
            return previous;
        }
        registry.put(updated);
        onChange.run();
        call(new WaystoneChangedEvent(updated, previous));
        return updated;
    }

    private void call(Event event) {
        plugin.getServer().getPluginManager().callEvent(event);
    }
}
