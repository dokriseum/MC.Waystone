package io.github.dokriseum.waystone.menu;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Leitet Klicks an das offene {@link ClickMenu} weiter und verhindert, dass man etwas herausnimmt. */
public final class MenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        ClickMenu.of(event.getView().getTopInventory()).ifPresent(menu -> {
            event.setCancelled(true);
            if (event.getRawSlot() < menu.getInventory().getSize()) {
                menu.click(event.getRawSlot());
            }
        });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (ClickMenu.of(event.getView().getTopInventory()).isPresent()) {
            event.setCancelled(true);
        }
    }

    /** Offene Menüs würden nach dem Abschalten ohne Schutz vor dem Herausnehmen zurückbleiben. */
    public static void closeAll(Server server) {
        for (Player player : server.getOnlinePlayers()) {
            if (ClickMenu.of(player.getOpenInventory().getTopInventory()).isPresent()) {
                player.closeInventory();
            }
        }
    }
}
