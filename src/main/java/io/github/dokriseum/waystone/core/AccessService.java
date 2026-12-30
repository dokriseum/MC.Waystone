package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.api.AccessFilter;
import io.github.dokriseum.waystone.api.ExtensionPoint;
import io.github.dokriseum.waystone.model.Scope;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Beantwortet, wer was mit einem Wegschrein darf. */
public final class AccessService {

    private final WaystoneRegistry registry;
    private final ExtensionPoint<AccessFilter> filters;
    private final ExtensionPoint<Predicate<Waystone>> readiness;

    public AccessService(
            WaystoneRegistry registry,
            ExtensionPoint<AccessFilter> filters,
            ExtensionPoint<Predicate<Waystone>> readiness) {
        this.registry = registry;
        this.filters = filters;
        this.readiness = readiness;
    }

    /** Ob ein Wegschrein fertig ist. Ohne das nötige Schild ist er zum Beispiel noch nicht benutzbar. */
    public boolean isReady(Waystone waystone) {
        return readiness.all().stream().allMatch(condition -> condition.test(waystone));
    }

    /**
     * Sehen und als Ziel wählen. Die Konsole sieht alles.
     *
     * <p>Ob ein Wegschrein fertig ist und in dieser Welt auftaucht, gilt auch für Admins. Sonst sähen
     * sie lokale Wegschreine überall und könnten die Einstellung nicht beurteilen.
     */
    public boolean canUse(CommandSender sender, Waystone waystone) {
        if (!(sender instanceof Player player)) {
            return true;
        }
        return isReady(waystone)
                && isInScope(player, waystone)
                && (player.hasPermission(Permissions.ADMIN)
                        || filters.all().stream().allMatch(filter -> filter.allows(player, waystone)));
    }

    /**
     * Prüft ein Recht, das sich auf einen bestimmten Wegschrein bezieht. Für fremde Wegschreine braucht
     * man zusätzlich dasselbe Recht mit der Endung {@code .others}. Mit {@code waystone.admin} geht alles.
     */
    public boolean may(CommandSender sender, String permission, Waystone waystone) {
        return sender.hasPermission(Permissions.ADMIN)
                || sender.hasPermission(permission)
                        && (isOwner(sender, waystone) || sender.hasPermission(permission + Permissions.OTHERS_SUFFIX));
    }

    /** Die Meldung, warum {@link #may} abgelehnt hat: fehlendes Recht oder fremder Wegschrein. */
    public String refusalKey(CommandSender sender, String permission) {
        return sender.hasPermission(permission) ? "protected" : "no-permission";
    }

    /** Alle Wegschreine in geladenen Welten, die jemand benutzen darf. */
    public List<Waystone> usableBy(CommandSender sender) {
        return registry.all().stream()
                .filter(waystone -> waystone.pos().world().isPresent())
                .filter(waystone -> canUse(sender, waystone))
                .toList();
    }

    private static boolean isInScope(Player player, Waystone waystone) {
        return waystone.scope() == Scope.GLOBAL
                || waystone.pos().worldId().equals(player.getWorld().getUID())
                || player.hasPermission(Permissions.BYPASS_SCOPE);
    }

    private static boolean isOwner(CommandSender sender, Waystone waystone) {
        return sender instanceof Player player && waystone.isOwner(player.getUniqueId());
    }
}
