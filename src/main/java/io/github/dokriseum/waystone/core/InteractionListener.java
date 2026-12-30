package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.api.ExtensionPoint;
import io.github.dokriseum.waystone.api.InteractionHandler;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.Optional;
import org.bukkit.GameMode;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Reicht den Rechtsklick auf einen Wegschrein an die eingehängten Bausteine weiter. */
public final class InteractionListener implements Listener {

    private final WaystoneRegistry registry;
    private final WaystoneService service;
    private final Messages messages;
    private final ExtensionPoint<InteractionHandler> handlers;
    private boolean requireSneaking;

    public InteractionListener(
            WaystoneRegistry registry,
            WaystoneService service,
            Messages messages,
            ExtensionPoint<InteractionHandler> handlers) {
        this.registry = registry;
        this.service = service;
        this.messages = messages;
        this.handlers = handlers;
    }

    public void configure(ConfigReader config) {
        requireSneaking = config.bool("require-sneaking");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.useInteractedBlock() == Event.Result.DENY
                || player.isSneaking() != requireSneaking
                || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        Optional<Waystone> clicked = registry.at(event.getClickedBlock());
        if (clicked.isEmpty()
                || !clicked.get().hasSign() && isSign(event.getItem())
                || !service.verify(clicked.get())) {
            return;
        }
        // Beim Prüfen kann aufgefallen sein, dass das Schild fehlt.
        Waystone waystone = registry.byId(clicked.get().id()).orElseThrow();
        // Beide Hände sperren, sonst setzt die Zweithand noch einen Block.
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (!player.hasPermission(Permissions.USE)) {
            messages.send(player, "no-permission");
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        for (InteractionHandler handler : handlers.all()) {
            if (handler.handle(player, waystone, item)) {
                return;
            }
        }
    }

    /** Ein Schild soll man ohne Schleichen an einen Wegschrein hängen können, der noch keines hat. */
    private static boolean isSign(ItemStack item) {
        return item != null && Tag.STANDING_SIGNS.isTagged(item.getType());
    }
}
