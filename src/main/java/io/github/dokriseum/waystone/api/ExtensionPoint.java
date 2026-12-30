package io.github.dokriseum.waystone.api;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Eine Stelle, an der Module und fremde Plugins eigene Bausteine einhängen können.
 * Kleinere Ordnungszahlen kommen zuerst dran.
 */
public final class ExtensionPoint<T> {

    private record Entry<T>(int order, T extension) {}

    private List<Entry<T>> entries = List.of();
    private List<T> extensions = List.of();

    /**
     * Hängt einen Baustein ein.
     *
     * @return entfernt den Baustein wieder
     */
    public Runnable register(int order, T extension) {
        Entry<T> entry = new Entry<>(order, extension);
        List<Entry<T>> changed = new ArrayList<>(entries);
        changed.add(entry);
        changed.sort(Comparator.comparingInt(Entry::order));
        update(changed);
        return () -> {
            List<Entry<T>> remaining = new ArrayList<>(entries);
            remaining.removeIf(candidate -> candidate == entry);
            update(remaining);
        };
    }

    /** Alle Bausteine in ihrer Reihenfolge. Die Liste ändert sich nachträglich nicht. */
    public List<T> all() {
        return extensions;
    }

    private void update(List<Entry<T>> changed) {
        entries = List.copyOf(changed);
        extensions = entries.stream().map(Entry::extension).toList();
    }
}
