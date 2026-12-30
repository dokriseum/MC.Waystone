package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.ExtensionPoint;
import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.teleport.rule.CombatRule;
import io.github.dokriseum.waystone.teleport.rule.CooldownRule;
import io.github.dokriseum.waystone.teleport.rule.CostRule;
import io.github.dokriseum.waystone.teleport.rule.DistanceRule;
import io.github.dokriseum.waystone.teleport.rule.WorldRule;

/** Hängt die mitgelieferten Reiseregeln ein. Den Ablauf selbst kennt der TeleportService. */
public final class TeleportModule implements WaystoneModule {

    @Override
    public String id() {
        return "teleport";
    }

    @Override
    public void enable(ModuleContext context) {
        ConfigReader config = context.config();
        Messages messages = context.api().messages();
        ExtensionPoint<TeleportRule> rules = context.api().teleportRules();

        context.extend(rules, 100, new WorldRule(
                config.bool("cross-world"), config.strings("blocked-worlds"), messages));

        int maxDistance = config.integer("max-distance", 0);
        if (maxDistance > 0) {
            context.extend(rules, 200, new DistanceRule(maxDistance, messages));
        }
        int combatSeconds = config.integer("combat-block-seconds", 0);
        if (combatSeconds > 0) {
            CombatRule combat = new CombatRule(combatSeconds, messages);
            context.listen(combat);
            context.extend(rules, 300, combat);
        }
        int cooldownSeconds = config.integer("cooldown-seconds", 0);
        if (cooldownSeconds > 0) {
            context.extend(rules, 400, new CooldownRule(cooldownSeconds, messages));
        }
        context.extend(rules, 500, new CostRule(context.api().teleports().cost(), messages));
    }
}
