package io.github.dokriseum.waystone.model;

/** In welchen Welten ein Wegschrein als Ziel auftaucht. */
public enum Scope {
    /** In allen Welten. */
    GLOBAL,
    /** Nur in der Welt, in der er steht. */
    LOCAL;

    public Scope toggled() {
        return this == GLOBAL ? LOCAL : GLOBAL;
    }
}
