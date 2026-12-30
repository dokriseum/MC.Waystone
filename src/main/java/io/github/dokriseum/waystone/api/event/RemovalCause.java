package io.github.dokriseum.waystone.api.event;

/** Warum ein Wegschrein verschwunden ist. */
public enum RemovalCause {
    /** Jemand hat ihn abgebaut. */
    BROKEN,
    /** Jemand hat ihn per Befehl ausgeschaltet. */
    COMMAND,
    /** Seine Blöcke sind weg, zum Beispiel nach einer Explosion. */
    DESTROYED
}
