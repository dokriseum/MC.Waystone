package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.api.AccessFilter;
import io.github.dokriseum.waystone.api.ExtensionPoint;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** Beantwortet, wer was mit einem Wegschrein darf. */
public final class AccessService {

    public static final String ADMIN = "waystone.admin";
    public static final String USE = "waystone.use";

    private final WaystoneRegistry registry;
    private final ExtensionPoint<AccessFilter> filters;

    public AccessService(WaystoneRegistry registry, ExtensionPoint<AccessFilter> filters) {
        this.registry = registry;
        this.filters = filters;
    }

    /** Sehen und als Ziel wählen. Die Konsole sieht alles. */
    public boolean canUse(CommandSender sender, Waystone waystone) {
        if (sender.hasPermission(ADMIN) || !(sender instanceof Player player)) {
            return true;
        }
        return filters.all().stream().allMatch(filter -> filter.allows(player, waystone));
    }

    /** Umbenennen, abbauen und umstellen. */
    public boolean canManage(CommandSender sender, Waystone waystone) {
        return sender.hasPermission(ADMIN) || sender instanceof Player player && waystone.isOwner(player.getUniqueId());
    }

    /** Alle Wegschreine in geladenen Welten, die jemand benutzen darf. */
    public List<Waystone> usableBy(CommandSender sender) {
        return registry.all().stream()
                .filter(waystone -> waystone.pos().world().isPresent())
                .filter(waystone -> canUse(sender, waystone))
                .toList();
    }
}
