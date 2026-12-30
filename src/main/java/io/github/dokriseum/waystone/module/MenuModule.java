package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.menu.MenuSettings;
import io.github.dokriseum.waystone.menu.WaystoneMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Öffnet beim Rechtsklick das Menü mit den Zielen. */
public final class MenuModule implements WaystoneModule {

    @Override
    public String id() {
        return "menu";
    }

    @Override
    public void enable(ModuleContext context) {
        if (!context.config().bool("enabled")) {
            return;
        }
        MenuSettings settings = MenuSettings.read(context.config());
        context.listen(new Clicks());
        context.onDisable(() -> closeAll(context));
        context.extend(context.api().interactionHandlers(), InteractionOrder.MENU, (player, waystone, item) -> {
            new WaystoneMenu(context.plugin(), context.api(), settings, player, waystone).open();
            return true;
        });
    }

    /** Offene Menüs würden sonst ohne Schutz vor dem Herausnehmen zurückbleiben. */
    private static void closeAll(ModuleContext context) {
        for (Player player : context.plugin().getServer().getOnlinePlayers()) {
            if (WaystoneMenu.of(player.getOpenInventory().getTopInventory()).isPresent()) {
                player.closeInventory();
            }
        }
    }

    private static final class Clicks implements Listener {

        @EventHandler
        public void onClick(InventoryClickEvent event) {
            WaystoneMenu.of(event.getView().getTopInventory()).ifPresent(menu -> {
                event.setCancelled(true);
                if (event.getRawSlot() < menu.getInventory().getSize()) {
                    menu.click(event.getRawSlot());
                }
            });
        }

        @EventHandler
        public void onDrag(InventoryDragEvent event) {
            if (WaystoneMenu.of(event.getView().getTopInventory()).isPresent()) {
                event.setCancelled(true);
            }
        }
    }
}
