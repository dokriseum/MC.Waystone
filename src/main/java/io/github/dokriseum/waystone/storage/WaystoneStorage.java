package io.github.dokriseum.waystone.storage;

import io.github.dokriseum.waystone.model.Waystone;
import java.io.IOException;
import java.util.Collection;
import java.util.List;

/** Wo die Wegschreine liegen. Für eine Datenbank genügt eine zweite Umsetzung dieser Schnittstelle. */
public interface WaystoneStorage {

    List<Waystone> load() throws IOException;

    /** Hält den aktuellen Stand fest. Das Schreiben selbst darf im Hintergrund passieren. */
    void save(Collection<Waystone> waystones);

    /** Schreibt alles, was noch aussteht, und gibt Ressourcen frei. */
    void close();
}
