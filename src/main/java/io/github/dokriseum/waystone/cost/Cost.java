package io.github.dokriseum.waystone.cost;

import io.github.dokriseum.waystone.api.CostPart;
import io.github.dokriseum.waystone.api.CostType;
import io.github.dokriseum.waystone.api.ExtensionPoint;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.Permissions;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

/** Ein vollständiger Preis aus einem Abschnitt {@code cost}. */
public final class Cost {

    private final ExtensionPoint<CostType> types;
    private final ConfigReader config;
    private final Messages messages;
    private List<CostType> readTypes;
    private List<CostPart> parts;

    public Cost(ExtensionPoint<CostType> types, ConfigReader config, Messages messages) {
        this.types = types;
        this.config = config;
        this.messages = messages;
        parts();
    }

    public boolean canAfford(Player player, double distance) {
        return isExempt(player) || parts().stream().allMatch(part -> part.canAfford(player, distance));
    }

    public void take(Player player, double distance) {
        if (!isExempt(player)) {
            parts().forEach(part -> part.take(player, distance));
        }
    }

    public void refund(Player player, double distance) {
        if (!isExempt(player)) {
            parts().forEach(part -> part.refund(player, distance));
        }
    }

    public String describe(double distance) {
        String text = parts().stream()
                .map(part -> part.describe(distance))
                .filter(part -> !part.isEmpty())
                .collect(Collectors.joining(", "));
        return text.isEmpty() ? messages.text("word-free") : text;
    }

    /** Wer im Kreativmodus ist, hat ohnehin alles und zahlt deshalb nichts. */
    private static boolean isExempt(Player player) {
        return player.getGameMode() == GameMode.CREATIVE || player.hasPermission(Permissions.BYPASS_COST);
    }

    /** Liest neu ein, sobald ein anderes Plugin eine weitere Art von Kosten angemeldet hat. */
    private List<CostPart> parts() {
        List<CostType> current = types.all();
        if (current != readTypes) {
            readTypes = current;
            parts = current.stream().flatMap(type -> type.read(config).stream()).toList();
        }
        return parts;
    }
}
