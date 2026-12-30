package io.github.dokriseum.waystone.api;

import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Reagiert auf den Rechtsklick an einem Wegschrein. */
@FunctionalInterface
public interface InteractionHandler {

    /**
     * @param item Gegenstand in der Haupthand, eventuell Luft
     * @return {@code true}, wenn der Klick erledigt ist und kein weiterer Baustein drankommt
     */
    boolean handle(Player player, Waystone waystone, ItemStack item);
}
