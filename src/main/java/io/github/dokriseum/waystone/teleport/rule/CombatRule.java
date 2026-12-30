package io.github.dokriseum.waystone.teleport.rule;

import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.teleport.TeleportContext;
import java.util.Optional;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** Keine Flucht aus dem Kampf zwischen Spielern. */
public final class CombatRule implements TeleportRule, Listener {

    private final Timer timer;
    private final Messages messages;

    public CombatRule(int seconds, Messages messages) {
        this.timer = new Timer(seconds);
        this.messages = messages;
    }

    @Override
    public Optional<String> problem(TeleportContext context) {
        long seconds = timer.secondsLeft(context.player().getUniqueId());
        return seconds == 0 || context.player().hasPermission(Permissions.BYPASS_COMBAT)
                ? Optional.empty()
                : Optional.of(messages.text("teleport-combat", "seconds", seconds));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFight(EntityDamageByEntityEvent event) {
        Entity attacker = event.getDamager();
        if (attacker instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            attacker = shooter;
        }
        if (event.getEntity() instanceof Player victim && attacker instanceof Player && !victim.equals(attacker)) {
            timer.start(victim.getUniqueId());
            timer.start(attacker.getUniqueId());
        }
    }
}
