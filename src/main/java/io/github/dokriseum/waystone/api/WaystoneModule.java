package io.github.dokriseum.waystone.api;

/**
 * Eine abgeschlossene Funktion des Plugins.
 *
 * <p>Alles, was ein Modul über den {@link ModuleContext} anmeldet (Listener, Aufgaben, Bausteine),
 * räumt das Plugin beim Abschalten selbst wieder auf. Bei /waystone reload wird jedes Modul aus- und
 * wieder eingeschaltet. {@link #enable} muss deshalb mehrfach laufen können.
 */
public interface WaystoneModule {

    /** Name des Moduls und zugleich sein Abschnitt in der config.yml. */
    String id();

    void enable(ModuleContext context);
}
