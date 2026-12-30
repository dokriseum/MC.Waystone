package io.github.dokriseum.waystone.menu;

import io.github.dokriseum.waystone.api.MenuButton;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.WaystonePlaceholders;
import io.github.dokriseum.waystone.model.Waystone;
import io.github.dokriseum.waystone.teleport.TeleportContext;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** Das geöffnete Menü einer Person an einem bestimmten Wegschrein. */
public final class WaystoneMenu implements InventoryHolder {

    private static final int COLUMNS = 9;
    private static final int PREVIOUS = 0;
    private static final int PAGE = 4;
    private static final int NEXT = 8;

    private final Plugin plugin;
    private final WaystoneApi api;
    private final MenuSettings settings;
    private final Player player;
    private final UUID originId;
    private final Inventory inventory;
    private final int pageSize;
    /** Was ein Klick auf einen Platz bewirkt. Wird bei jedem Zeichnen neu gefüllt. */
    private final Map<Integer, Runnable> actions = new HashMap<>();
    private int page;

    public WaystoneMenu(Plugin plugin, WaystoneApi api, MenuSettings settings, Player player, Waystone origin) {
        this.plugin = plugin;
        this.api = api;
        this.settings = settings;
        this.player = player;
        this.originId = origin.id();
        this.pageSize = settings.rows() * COLUMNS;
        this.inventory = Bukkit.createInventory(
                this,
                pageSize + COLUMNS,
                api.messages().format(settings.title(), "name", origin.name()));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open() {
        api.registry().byId(originId).ifPresent(origin -> {
            draw(origin);
            player.openInventory(inventory);
        });
    }

    public void click(int slot) {
        Runnable action = actions.get(slot);
        if (action != null) {
            action.run();
        }
    }

    private void redraw() {
        api.registry().byId(originId).ifPresentOrElse(this::draw, this::closeSoon);
    }

    private void draw(Waystone origin) {
        inventory.clear();
        actions.clear();
        List<TeleportContext> targets = targets(origin);
        int pages = Math.max(1, Math.ceilDiv(targets.size(), pageSize));
        page = Math.clamp(page, 0, pages - 1);

        int first = page * pageSize;
        for (int slot = 0; slot < pageSize && first + slot < targets.size(); slot++) {
            TeleportContext target = targets.get(first + slot);
            set(slot, entry(target), () -> {
                closeSoon();
                api.teleports().request(player, origin, target.target());
            });
        }
        drawButtons(origin, pages, targets.isEmpty());
    }

    private void drawButtons(Waystone origin, int pages, boolean empty) {
        Messages messages = api.messages();
        for (int column = 0; column < COLUMNS; column++) {
            set(pageSize + column, icon(settings.fillerIcon(), " "), null);
        }
        if (page > 0) {
            set(pageSize + PREVIOUS, icon(settings.previousIcon(), messages.text("menu-previous")), () -> turn(-1));
        }
        if (page < pages - 1) {
            set(pageSize + NEXT, icon(settings.nextIcon(), messages.text("menu-next")), () -> turn(1));
        }
        String info = empty
                ? messages.text("menu-empty")
                : messages.text("menu-page", "page", page + 1, "pages", pages);
        set(pageSize + PAGE, icon(Material.PAPER, info), null);

        for (MenuButton button : api.menuButtons().all()) {
            button.icon(player, origin).ifPresent(icon -> set(pageSize + button.column(), icon, () -> {
                api.registry().byId(originId).ifPresent(current -> button.click(player, current));
                redraw();
            }));
        }
    }

    private void turn(int direction) {
        page += direction;
        redraw();
    }

    private void set(int slot, ItemStack icon, Runnable action) {
        inventory.setItem(slot, icon);
        if (action != null) {
            actions.put(slot, action);
        }
    }

    private List<TeleportContext> targets(Waystone origin) {
        return api.access().usableBy(player).stream()
                .filter(waystone -> !waystone.id().equals(originId))
                .map(waystone -> api.teleports().preview(player, origin, waystone))
                .sorted(order())
                .toList();
    }

    private Comparator<TeleportContext> order() {
        Comparator<TeleportContext> byName =
                Comparator.comparing(context -> NamePolicy.key(context.target().name()));
        return switch (settings.sort()) {
            case NAME -> byName;
            case DISTANCE -> Comparator.comparing(TeleportContext::otherWorld)
                    .thenComparing(TeleportContext::distance)
                    .thenComparing(byName);
            case CREATED -> Comparator.comparing(context -> context.target().createdAt());
        };
    }

    private ItemStack entry(TeleportContext context) {
        Messages messages = api.messages();
        Map<String, String> values = WaystonePlaceholders.of(context.target(), messages);
        values.put("distance", context.otherWorld()
                ? messages.text("word-other-world")
                : messages.text("word-blocks", "amount", Math.round(context.distance())));
        values.put("cost", api.teleports().cost().describe(context.distance()));
        return Icons.create(
                entryIcon(context.target()),
                messages.format(settings.entryName(), values),
                messages.format(settings.entryLore(), values));
    }

    private Material entryIcon(Waystone waystone) {
        if (settings.icon() != null) {
            return settings.icon();
        }
        // Manche Blöcke gibt es nicht als Gegenstand.
        return waystone.base().isItem() ? waystone.base() : Material.STONE;
    }

    private static ItemStack icon(Material material, String name) {
        return Icons.create(material, name, List.of());
    }

    /** Während eines Klicks darf man ein Inventar nicht schließen, deshalb erst im nächsten Tick. */
    private void closeSoon() {
        Bukkit.getScheduler().runTask(plugin, () -> of(player.getOpenInventory().getTopInventory())
                .filter(open -> open == this)
                .ifPresent(open -> player.closeInventory()));
    }

    /** Das Menü hinter einem Inventar, falls es eines ist. {@code null} zählt als keines. */
    public static Optional<WaystoneMenu> of(Inventory inventory) {
        return inventory != null && inventory.getHolder() instanceof WaystoneMenu menu
                ? Optional.of(menu)
                : Optional.empty();
    }
}
