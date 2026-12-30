package io.github.dokriseum.waystone.teleport.rule;

import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.teleport.TeleportContext;
import java.util.List;
import java.util.Optional;
import org.bukkit.World;

/** Gesperrte Welten und Reisen zwischen Welten. */
public record WorldRule(boolean crossWorld, List<String> blockedWorlds, Messages messages) implements TeleportRule {

    @Override
    public Optional<String> problem(TeleportContext context) {
        if (context.otherWorld() && !(crossWorld && context.player().hasPermission(Permissions.CROSS_WORLD))) {
            return Optional.of(messages.text("teleport-cross-world"));
        }
        boolean fromBlocked = blockedWorlds.contains(context.player().getWorld().getName());
        boolean toBlocked = context.target().pos().world()
                .map(World::getName)
                .filter(blockedWorlds::contains)
                .isPresent();
        return fromBlocked || toBlocked
                ? Optional.of(messages.text("teleport-blocked-world"))
                : Optional.empty();
    }
}
