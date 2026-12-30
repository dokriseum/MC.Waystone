package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Umbenennen durch Anklicken mit einem beschrifteten Gegenstand. */
public final class RenameItemModule implements WaystoneModule {

    @Override
    public String id() {
        return "rename-item";
    }

    @Override
    public void enable(ModuleContext context) {
        if (!context.config().bool("enabled")) {
            return;
        }
        Material tool = context.config().item("item");
        boolean consume = context.config().bool("consume");
        context.extend(
                context.api().interactionHandlers(),
                InteractionOrder.RENAME,
                (player, waystone, item) -> rename(context.api(), player, waystone, item, tool, consume));
    }

    private static boolean rename(
            WaystoneApi api, Player player, Waystone waystone, ItemStack item, Material tool, boolean consume) {
        ItemMeta meta = item.getItemMeta();
        if (item.getType() != tool || meta == null || !meta.hasDisplayName()) {
            return false;
        }
        if (!api.access().may(player, Permissions.RENAME, waystone)) {
            String refusal = api.access().refusalKey(player, Permissions.RENAME);
            api.messages().send(player, refusal, "owner", waystone.ownerName());
            return true;
        }
        NamePolicy.Result result = api.names().check(player, meta.getDisplayName(), waystone);
        if (!result.isValid()) {
            if (!result.problem().isEmpty()) {
                player.sendMessage(result.problem());
            }
            return true;
        }
        if (result.name().equals(waystone.name())) {
            return true;
        }
        api.waystones().update(waystone.id(), current -> current.withName(result.name()));
        if (consume && player.getGameMode() != GameMode.CREATIVE) {
            item.setAmount(item.getAmount() - 1);
            player.getInventory().setItemInMainHand(item);
        }
        api.messages().send(player, "renamed", "old", waystone.name(), "name", result.name());
        return true;
    }
}
