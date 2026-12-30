package io.github.dokriseum.waystone.teleport.rule;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Merkt sich pro Person, wie lange noch gewartet werden muss. */
final class Timer {

    private final long durationNanos;
    private final Map<UUID, Long> startedAt = new HashMap<>();

    Timer(int seconds) {
        this.durationNanos = seconds * 1_000_000_000L;
    }

    void start(UUID id) {
        long now = System.nanoTime();
        startedAt.values().removeIf(start -> now - start >= durationNanos);
        startedAt.put(id, now);
    }

    void stop(UUID id) {
        startedAt.remove(id);
    }

    /** Verbleibende Sekunden, aufgerundet. 0 heißt: abgelaufen. */
    long secondsLeft(UUID id) {
        Long start = startedAt.get(id);
        if (start == null) {
            return 0;
        }
        long left = durationNanos - (System.nanoTime() - start);
        return left <= 0 ? 0 : Math.ceilDiv(left, 1_000_000_000L);
    }
}
