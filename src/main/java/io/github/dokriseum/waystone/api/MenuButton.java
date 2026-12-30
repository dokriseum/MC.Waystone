package io.github.dokriseum.waystone.api;

import io.github.dokriseum.waystone.model.Waystone;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Ein zusätzlicher Knopf im Menü mit den Zielen oder in den Einstellungen am Schild. */
public interface MenuButton {

    /**
     * Platz in der Reihe von 0 bis 8. Im Menü mit den Zielen sind 0 (zurück), 4 (Seite), 6
     * (Sichtbarkeit) und 8 (weiter) belegt, in den Einstellungen 2 (Name), 4 (Reichweite) und 6
     * (Sichtbarkeit).
     */
    int column();

    /**
     * @param waystone der Wegschrein, dessen Menü offen ist
     * @return leer, wenn die Person den Knopf nicht sehen soll
     */
    Optional<ItemStack> icon(Player player, Waystone waystone);

    /** Danach wird das Menü neu gezeichnet. */
    void click(Player player, Waystone waystone);
}
