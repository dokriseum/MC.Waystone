package io.github.dokriseum.waystone.menu;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Baut beschriftete Gegenstände für Menüs. */
public final class Icons {

    private Icons() {}

    public static ItemStack create(Material material, String name, List<String> lore) {
        ItemStack icon = new ItemStack(material);
        ItemMeta meta = icon.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            meta.addItemFlags(ItemFlag.values());
            icon.setItemMeta(meta);
        }
        return icon;
    }
}
