package io.github.dokriseum.waystone.api.event;

import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

/** Jemand will einen Wegschrein bauen. Wird das Ereignis abgebrochen, bleiben es normale Blöcke. */
public final class WaystoneCreateEvent extends WaystoneEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private boolean cancelled;

    public WaystoneCreateEvent(Waystone waystone, Player player) {
        super(waystone);
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
