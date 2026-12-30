package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.api.event.RemovalCause;
import io.github.dokriseum.waystone.api.event.WaystoneChangedEvent;
import io.github.dokriseum.waystone.api.event.WaystoneCreateEvent;
import io.github.dokriseum.waystone.api.event.WaystoneCreatedEvent;
import io.github.dokriseum.waystone.api.event.WaystoneRemovedEvent;
import io.github.dokriseum.waystone.model.Waystone;
import io.github.dokriseum.waystone.structure.Blueprints;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.bukkit.Material;
import org.bukkit.Tag;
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
        boolean intact =
                lower == waystone.base() && upper == waystone.activator() || blueprints.matches(lower, upper);
        if (!intact) {
            remove(waystone, RemovalCause.DESTROYED, null);
            return false;
        }
        update(waystone.id(), WaystoneService::withoutMissingSign);
        return true;
    }

    /**
     * Ändert einen Wegschrein. Die Änderung setzt immer auf der neuesten Fassung auf, zum Beispiel
     * {@code update(id, waystone -> waystone.withScope(Scope.LOCAL))}. Neue Namen müssen vorher durch
     * {@link NamePolicy#check} gelaufen sein.
     *
     * @return die neue Fassung, oder leer, wenn es den Wegschrein nicht mehr gibt
     */
    public Optional<Waystone> update(UUID id, UnaryOperator<Waystone> change) {
        return registry.byId(id).map(previous -> store(previous, change.apply(previous)));
    }

    private static Waystone withoutMissingSign(Waystone waystone) {
        boolean missing = waystone.hasSign()
                && waystone.sign().isLoaded()
                && waystone.sign().block()
                        .filter(block -> Tag.SIGNS.isTagged(block.getType()))
                        .isEmpty();
        return missing ? waystone.withSign(null) : waystone;
    }

    private Waystone store(Waystone previous, Waystone updated) {
        if (previous.equals(updated)) {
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
