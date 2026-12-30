package io.github.dokriseum.waystone.api.event;

import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;

/** Eine Reise steht unmittelbar bevor. {@link #getWaystone()} ist das Ziel. */
public final class WaystoneTeleportEvent extends WaystoneEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final Waystone origin;
    private final Location destination;
    private boolean cancelled;

    public WaystoneTeleportEvent(Waystone waystone, Player player, Waystone origin, Location destination) {
        super(waystone);
        this.player = player;
        this.origin = origin;
        this.destination = destination;
    }

    public Player getPlayer() {
        return player;
    }

    /** Der Startpunkt, oder {@code null} bei einer Reise per Befehl. */
    public Waystone getOrigin() {
        return origin;
    }

    public Location getDestination() {
        return destination;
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
