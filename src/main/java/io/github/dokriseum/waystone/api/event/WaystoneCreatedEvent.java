package io.github.dokriseum.waystone.api.event;

import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

/** Ein Wegschrein ist aktiv geworden. */
public final class WaystoneCreatedEvent extends WaystoneEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;

    public WaystoneCreatedEvent(Waystone waystone, Player player) {
        super(waystone);
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
