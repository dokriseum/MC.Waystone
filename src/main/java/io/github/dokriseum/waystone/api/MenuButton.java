package io.github.dokriseum.waystone.api;

import io.github.dokriseum.waystone.model.Waystone;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Ein zusätzlicher Knopf in der unteren Reihe des Menüs. */
public interface MenuButton {

    /** Platz in der unteren Reihe von 0 bis 8. Belegt sind 0 (zurück), 4 (Seite) und 8 (weiter). */
    int column();

    /**
     * @param origin der Wegschrein, dessen Menü offen ist
     * @return leer, wenn die Person den Knopf nicht sehen soll
     */
    Optional<ItemStack> icon(Player player, Waystone origin);

    /** Danach wird das Menü neu gezeichnet. */
    void click(Player player, Waystone origin);
}
