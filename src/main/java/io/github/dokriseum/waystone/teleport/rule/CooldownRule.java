package io.github.dokriseum.waystone.teleport.rule;

import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.teleport.TeleportContext;
import java.util.Optional;

/** Pause zwischen zwei Reisen. */
public final class CooldownRule implements TeleportRule {

    private final Timer timer;
    private final Messages messages;

    public CooldownRule(int seconds, Messages messages) {
        this.timer = new Timer(seconds);
        this.messages = messages;
    }

    @Override
    public Optional<String> problem(TeleportContext context) {
        long seconds = timer.secondsLeft(context.player().getUniqueId());
        return seconds == 0 || context.player().hasPermission(Permissions.BYPASS_COOLDOWN)
                ? Optional.empty()
                : Optional.of(messages.text("teleport-cooldown", "seconds", seconds));
    }

    @Override
    public void apply(TeleportContext context) {
        timer.start(context.player().getUniqueId());
    }

    @Override
    public void revert(TeleportContext context) {
        timer.stop(context.player().getUniqueId());
    }
}
