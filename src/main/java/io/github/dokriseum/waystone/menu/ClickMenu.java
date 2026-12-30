package io.github.dokriseum.waystone.menu;

import io.github.dokriseum.waystone.api.MenuButton;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** Grundlage für Kistenmenüs, die zu einem Wegschrein gehören. Herausnehmen kann man nichts. */
public abstract class ClickMenu implements InventoryHolder {

    protected static final int COLUMNS = 9;

    protected final WaystoneApi api;
    protected final Player player;
    private final Plugin plugin;
    private final UUID waystoneId;
    private final Inventory inventory;
    /** Was ein Klick auf einen Platz bewirkt. Wird bei jedem Zeichnen neu gefüllt. */
    private final Map<Integer, Runnable> actions = new HashMap<>();

    protected ClickMenu(Plugin plugin, WaystoneApi api, Player player, Waystone waystone, int rows, String title) {
        this.plugin = plugin;
        this.api = api;
        this.player = player;
        this.waystoneId = waystone.id();
        this.inventory = Bukkit.createInventory(this, rows * COLUMNS, title);
    }

    /** Füllt das leere Menü. */
    protected abstract void draw(Waystone waystone);

    @Override
    public final Inventory getInventory() {
        return inventory;
    }

    public final void open() {
        redraw();
        player.openInventory(inventory);
    }

    final void click(int slot) {
        Runnable action = actions.get(slot);
        if (action != null) {
            action.run();
        }
    }

    /** Zeichnet neu. Gibt es den Wegschrein nicht mehr, schließt sich das Menü. */
    protected final void redraw() {
        inventory.clear();
        actions.clear();
        api.registry().byId(waystoneId).ifPresentOrElse(this::draw, this::closeSoon);
    }

    /** @param action wird beim Klick ausgeführt, oder {@code null} */
    protected final void set(int slot, ItemStack icon, Runnable action) {
        inventory.setItem(slot, icon);
        if (action == null) {
            actions.remove(slot);
        } else {
            actions.put(slot, action);
        }
    }

    /** Setzt eingehängte Knöpfe in eine Reihe. */
    protected final void drawButtons(List<MenuButton> buttons, int firstSlot, Waystone waystone) {
        for (MenuButton button : buttons) {
            button.icon(player, waystone).ifPresent(icon -> set(firstSlot + button.column(), icon, () -> {
                api.registry().byId(waystoneId).ifPresent(current -> button.click(player, current));
                redraw();
            }));
        }
    }

    /** Während eines Klicks darf man ein Inventar nicht schließen, deshalb erst im nächsten Tick. */
    protected final void closeSoon() {
        Bukkit.getScheduler().runTask(plugin, () -> of(player.getOpenInventory().getTopInventory())
                .filter(open -> open == this)
                .ifPresent(open -> player.closeInventory()));
    }

    /** Das Menü hinter einem Inventar, falls es eines ist. {@code null} zählt als keines. */
    public static Optional<ClickMenu> of(Inventory inventory) {
        return inventory != null && inventory.getHolder() instanceof ClickMenu menu
                ? Optional.of(menu)
                : Optional.empty();
    }
}
