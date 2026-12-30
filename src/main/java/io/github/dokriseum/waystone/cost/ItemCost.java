package io.github.dokriseum.waystone.cost;

import io.github.dokriseum.waystone.api.CostPart;
import io.github.dokriseum.waystone.api.CostType;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.config.Messages;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Bezahlen mit Gegenständen aus dem Inventar. */
public record ItemCost(Map<Material, Integer> items, Messages messages) implements CostPart {

    private static final int MAX = 36 * 64;

    public static CostType type(Messages messages) {
        return config -> {
            ConfigReader section = config.section("items");
            Map<Material, Integer> items = new LinkedHashMap<>();
            for (String name : section.keys()) {
                Material material = Material.matchMaterial(name);
                if (material == null || !material.isItem() || material.isAir()) {
                    section.warn(name, "diesen Gegenstand gibt es nicht");
                    continue;
                }
                int amount = section.integer(name, 0, MAX);
                if (amount > 0) {
                    items.merge(material, amount, Integer::sum);
                }
            }
            return items.isEmpty() ? Optional.empty() : Optional.of(new ItemCost(items, messages));
        };
    }

    @Override
    public boolean canAfford(Player player, double distance) {
        return items.entrySet().stream().allMatch(item -> count(player, item.getKey()) >= item.getValue());
    }

    @Override
    public void take(Player player, double distance) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        items.forEach((material, amount) -> {
            int missing = amount;
            for (int slot = 0; slot < contents.length && missing > 0; slot++) {
                ItemStack stack = contents[slot];
                if (stack == null || stack.getType() != material) {
                    continue;
                }
                int taken = Math.min(missing, stack.getAmount());
                missing -= taken;
                if (taken == stack.getAmount()) {
                    contents[slot] = null;
                } else {
                    stack.setAmount(stack.getAmount() - taken);
                }
            }
        });
        player.getInventory().setStorageContents(contents);
    }

    @Override
    public void refund(Player player, double distance) {
        items.forEach((material, amount) -> player.getInventory()
                .addItem(new ItemStack(material, amount))
                .values()
                .forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest)));
    }

    @Override
    public String describe(double distance) {
        return items.entrySet().stream()
                .map(item -> messages.text("word-item", "amount", item.getValue(), "item", label(item.getKey())))
                .collect(Collectors.joining(", "));
    }

    private static int count(Player player, Material material) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack != null && stack.getType() == material) {
                count += stack.getAmount();
            }
        }
        return count;
    }

    /** Aus ENDER_PEARL wird Ender Pearl. */
    private static String label(Material material) {
        StringBuilder label = new StringBuilder();
        for (String word : material.getKey().getKey().split("_")) {
            if (!label.isEmpty()) {
                label.append(' ');
            }
            label.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return label.toString();
    }
}
