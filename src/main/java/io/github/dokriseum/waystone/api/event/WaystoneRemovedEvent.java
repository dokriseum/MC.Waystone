package io.github.dokriseum.waystone.api.event;

import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

/** Ein Wegschrein ist nicht mehr aktiv. */
public final class WaystoneRemovedEvent extends WaystoneEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final RemovalCause cause;
    private final Player player;

    public WaystoneRemovedEvent(Waystone waystone, RemovalCause cause, Player player) {
        super(waystone);
        this.cause = cause;
        this.player = player;
    }

    public RemovalCause getCause() {
        return cause;
    }

    /** Wer ihn entfernt hat, oder {@code null}, wenn es niemand direkt war. */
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
