package io.github.dokriseum.waystone.menu;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.WaystonePlaceholders;
import io.github.dokriseum.waystone.model.Waystone;
import io.github.dokriseum.waystone.teleport.TeleportContext;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** Die Liste der Ziele, auf Wunsch nach Welten geordnet. */
public final class WaystoneMenu extends ClickMenu {

    private static final int PREVIOUS = 0;
    private static final int PAGE = 4;
    private static final int NEXT = 8;

    /** Eine Reihe im Menü. {@code world} ist {@code null}, wenn links kein Weltsymbol steht. */
    private record Row(World world, List<TeleportContext> targets) {}

    private final MenuSettings settings;
    private int page;

    public WaystoneMenu(Plugin plugin, WaystoneApi api, MenuSettings settings, Player player, Waystone origin) {
        super(
                plugin,
                api,
                player,
                origin,
                settings.rows() + 1,
                api.messages().format(settings.title(), "name", origin.name()));
        this.settings = settings;
    }

    @Override
    protected void draw(Waystone origin) {
        List<Row> rows = rows(targets(origin));
        int pages = Math.max(1, Math.ceilDiv(rows.size(), settings.rows()));
        page = Math.clamp(page, 0, pages - 1);

        List<Row> visible = rows.stream().skip((long) page * settings.rows()).limit(settings.rows()).toList();
        for (int index = 0; index < visible.size(); index++) {
            drawRow(visible.get(index), index * COLUMNS, origin);
        }
        drawNavigation(pages, rows.isEmpty());
        drawButtons(api.menuButtons().all(), buttonRow(), origin);
    }

    private void drawRow(Row row, int firstSlot, Waystone origin) {
        int slot = firstSlot;
        if (row.world() != null) {
            String name = api.messages().text("menu-world", "world", api.worlds().name(row.world().getName()));
            set(slot++, icon(api.worlds().icon(row.world()), name), null);
        }
        for (TeleportContext target : row.targets()) {
            set(slot++, entry(target), () -> {
                closeSoon();
                api.teleports().request(player, origin, target.target());
            });
        }
    }

    private void drawNavigation(int pages, boolean empty) {
        Messages messages = api.messages();
        for (int column = 0; column < COLUMNS; column++) {
            set(buttonRow() + column, icon(settings.fillerIcon(), " "), null);
        }
        if (page > 0) {
            set(buttonRow() + PREVIOUS, icon(settings.previousIcon(), messages.text("menu-previous")), () -> turn(-1));
        }
        if (page < pages - 1) {
            set(buttonRow() + NEXT, icon(settings.nextIcon(), messages.text("menu-next")), () -> turn(1));
        }
        String info = empty
                ? messages.text("menu-empty")
                : messages.text("menu-page", "page", page + 1, "pages", pages);
        set(buttonRow() + PAGE, icon(Material.PAPER, info), null);
    }

    private int buttonRow() {
        return settings.rows() * COLUMNS;
    }

    private void turn(int direction) {
        page += direction;
        redraw();
    }

    /** Teilt die Ziele auf Reihen auf. Nach Welten geordnet beginnt jede Welt mit einer neuen Reihe. */
    private List<Row> rows(List<TeleportContext> targets) {
        List<Row> rows = new ArrayList<>();
        if (!settings.groupByWorld()) {
            split(targets, COLUMNS).forEach(part -> rows.add(new Row(null, part)));
            return rows;
        }
        Map<World, List<TeleportContext>> byWorld = new LinkedHashMap<>();
        targets.stream()
                .sorted(worldOrder())
                .forEach(target -> byWorld.computeIfAbsent(worldOf(target), key -> new ArrayList<>()).add(target));
        byWorld.forEach((world, inWorld) ->
                split(inWorld, COLUMNS - 1).forEach(part -> rows.add(new Row(world, part))));
        return rows;
    }

    /** Die eigene Welt zuerst, dann wie in der Konfiguration, zuletzt nach Namen. */
    private Comparator<TeleportContext> worldOrder() {
        return Comparator.comparing(TeleportContext::otherWorld)
                .thenComparing(target -> api.worlds().order(worldOf(target).getName()))
                .thenComparing(target -> worldOf(target).getName());
    }

    private static World worldOf(TeleportContext target) {
        // Ziele in nicht geladenen Welten hat AccessService.usableBy schon aussortiert.
        return target.target().pos().world().orElseThrow();
    }

    private static <T> List<List<T>> split(List<T> list, int size) {
        List<List<T>> parts = new ArrayList<>();
        for (int start = 0; start < list.size(); start += size) {
            parts.add(list.subList(start, Math.min(list.size(), start + size)));
        }
        return parts;
    }

    private List<TeleportContext> targets(Waystone origin) {
        return api.access().usableBy(player).stream()
                .filter(waystone -> !waystone.id().equals(origin.id()))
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
        Map<String, String> values = WaystonePlaceholders.of(context.target(), api);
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
}
