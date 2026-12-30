package io.github.dokriseum.waystone.api.event;

import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.event.HandlerList;

/** Name, Sichtbarkeit, Reichweite oder Schild haben sich geändert. {@link #getWaystone()} ist die neue Fassung. */
public final class WaystoneChangedEvent extends WaystoneEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Waystone previous;

    public WaystoneChangedEvent(Waystone waystone, Waystone previous) {
        super(waystone);
        this.previous = previous;
    }

    /** Die Fassung vor der Änderung. */
    public Waystone getPrevious() {
        return previous;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
