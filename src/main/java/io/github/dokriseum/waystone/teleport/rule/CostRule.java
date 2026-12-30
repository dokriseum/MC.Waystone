package io.github.dokriseum.waystone.teleport.rule;

import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.cost.Cost;
import io.github.dokriseum.waystone.teleport.TeleportContext;
import java.util.Optional;

/** Preis einer Reise. */
public record CostRule(Cost cost, Messages messages) implements TeleportRule {

    @Override
    public Optional<String> problem(TeleportContext context) {
        return cost.canAfford(context.player(), context.distance())
                ? Optional.empty()
                : Optional.of(messages.text("teleport-cost", "cost", cost.describe(context.distance())));
    }

    @Override
    public void apply(TeleportContext context) {
        cost.take(context.player(), context.distance());
    }

    @Override
    public void revert(TeleportContext context) {
        cost.refund(context.player(), context.distance());
    }
}
