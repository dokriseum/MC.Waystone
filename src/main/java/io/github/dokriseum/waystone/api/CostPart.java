package io.github.dokriseum.waystone.api;

import org.bukkit.entity.Player;

/**
 * Ein Bestandteil eines Preises, zum Beispiel Erfahrungsstufen oder Gegenstände.
 * Die Entfernung ist in Blöcken angegeben und beim Bauen 0.
 */
public interface CostPart {

    boolean canAfford(Player player, double distance);

    void take(Player player, double distance);

    void refund(Player player, double distance);

    /** Text für das Menü. Leer, wenn bei dieser Entfernung nichts anfällt. */
    String describe(double distance);
}
