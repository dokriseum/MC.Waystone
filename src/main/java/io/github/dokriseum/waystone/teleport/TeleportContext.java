package io.github.dokriseum.waystone.teleport;

import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.entity.Player;

/**
 * Alles, was über eine Reise bekannt ist.
 *
 * @param origin     Startpunkt oder {@code null} bei einer Reise per Befehl
 * @param otherWorld ob das Ziel in einer anderen Welt liegt
 * @param distance   Entfernung in Blöcken, bei einer anderen Welt der eingestellte Ersatzwert
 */
public record TeleportContext(
        Player player, Waystone origin, Waystone target, boolean otherWorld, double distance) {}
