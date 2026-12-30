package io.github.dokriseum.waystone.api;

import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.entity.Player;

/** Entscheidet mit, ob jemand einen Wegschrein sehen und als Ziel wählen darf. */
@FunctionalInterface
public interface AccessFilter {

    boolean allows(Player player, Waystone waystone);
}
