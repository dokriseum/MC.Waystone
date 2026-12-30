package io.github.dokriseum.waystone.teleport.rule;

import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.teleport.TeleportContext;
import java.util.Optional;

/** Höchste Entfernung innerhalb einer Welt. */
public record DistanceRule(int maxDistance, Messages messages) implements TeleportRule {

    @Override
    public Optional<String> problem(TeleportContext context) {
        return !context.otherWorld() && context.distance() > maxDistance
                ? Optional.of(messages.text("teleport-too-far", "max", maxDistance))
                : Optional.empty();
    }
}
