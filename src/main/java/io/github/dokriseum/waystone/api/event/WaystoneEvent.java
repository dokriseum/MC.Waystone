package io.github.dokriseum.waystone.api.event;

import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.event.Event;

/** Gemeinsame Grundlage aller Ereignisse rund um einen Wegschrein. */
public abstract class WaystoneEvent extends Event {

    private final Waystone waystone;

    protected WaystoneEvent(Waystone waystone) {
        this.waystone = waystone;
    }

    public Waystone getWaystone() {
        return waystone;
    }
}
