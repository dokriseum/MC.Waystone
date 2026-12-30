package io.github.dokriseum.waystone.cost;

import io.github.dokriseum.waystone.api.CostPart;
import io.github.dokriseum.waystone.api.CostType;
import io.github.dokriseum.waystone.config.Messages;
import java.util.Optional;
import org.bukkit.entity.Player;

/** Bezahlen mit Erfahrungsstufen: ein fester Teil und ein Teil je 1000 Blöcke. */
public record XpCost(int fixed, double perThousandBlocks, Messages messages) implements CostPart {

    private static final int MAX = 100_000;

    public static CostType type(Messages messages) {
        return config -> {
            int fixed = config.integer("xp-levels", 0, MAX);
            double perThousandBlocks = config.decimal("xp-levels-per-1000-blocks", 0, MAX);
            return fixed == 0 && perThousandBlocks == 0
                    ? Optional.empty()
                    : Optional.of(new XpCost(fixed, perThousandBlocks, messages));
        };
    }

    int levels(double distance) {
        return fixed + (int) (perThousandBlocks * distance / 1000);
    }

    @Override
    public boolean canAfford(Player player, double distance) {
        return player.getLevel() >= levels(distance);
    }

    @Override
    public void take(Player player, double distance) {
        player.setLevel(player.getLevel() - levels(distance));
    }

    @Override
    public void refund(Player player, double distance) {
        player.setLevel(player.getLevel() + levels(distance));
    }

    @Override
    public String describe(double distance) {
        int levels = levels(distance);
        return levels == 0 ? "" : messages.text("word-levels", "amount", levels);
    }
}
