package io.github.dokriseum.waystone.module;

/** In welcher Reihenfolge die mitgelieferten Module auf einen Rechtsklick reagieren. */
public final class InteractionOrder {

    /** Auf ein fehlendes Schild hinweisen. */
    public static final int SIGN = 50;
    /** Fremde private Wegschreine abweisen. */
    public static final int VISIBILITY = 100;
    /** Als entdeckt merken. */
    public static final int DISCOVERY = 200;
    /** Umbenennen. */
    public static final int RENAME = 300;
    /** Menü öffnen, wenn sonst nichts passiert ist. */
    public static final int MENU = 1000;

    private InteractionOrder() {}
}
