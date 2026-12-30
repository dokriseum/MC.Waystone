package io.github.dokriseum.waystone.api;

import io.github.dokriseum.waystone.teleport.TeleportContext;
import java.util.Optional;

/**
 * Eine Bedingung für das Reisen, zum Beispiel eine Wartezeit oder ein Preis.
 *
 * <p>Ablauf: {@link #problem} läuft vor dem Countdown und noch einmal direkt vor der Reise. Hat keine
 * Regel etwas dagegen, folgt {@link #apply} und dann die Reise. Klappt sie nicht, folgt {@link #revert}.
 */
@FunctionalInterface
public interface TeleportRule {

    /** @return fertige Meldung, warum die Reise nicht geht, oder leer */
    Optional<String> problem(TeleportContext context);

    /** Nimmt zum Beispiel die Bezahlung. */
    default void apply(TeleportContext context) {}

    /** Macht {@link #apply} rückgängig. */
    default void revert(TeleportContext context) {}
}
