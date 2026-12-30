package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.MenuButton;
import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.command.TargetedCommand;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.menu.Icons;
import io.github.dokriseum.waystone.model.Visibility;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Öffentliche und private Wegschreine, samt Knopf im Menü und Befehl. */
public final class VisibilityModule implements WaystoneModule {

    @Override
    public String id() {
        return "visibility";
    }

    @Override
    public void enable(ModuleContext context) {
        if (!context.config().bool("enabled")) {
            return;
        }
        WaystoneApi api = context.api();
        context.extend(api.accessFilters(), 100, VisibilityModule::mayUse);
        context.extend(api.interactionHandlers(), InteractionOrder.VISIBILITY, (player, waystone, item) -> {
            if (mayUse(player, waystone) || player.hasPermission(Permissions.ADMIN)) {
                return false;
            }
            api.messages().send(player, "private");
            return true;
        });
        ToggleButton button = new ToggleButton(
                api, context.config().item("public-icon"), context.config().item("private-icon"));
        context.extend(api.menuButtons(), 100, button);
        context.extend(api.settingButtons(), 300, button);
        context.extend(api.subCommands(), 600, new TargetedCommand("visibility", "visibility", Permissions.VISIBILITY, api) {
            @Override
            protected void run(Player player, Waystone waystone, List<String> args) {
                toggle(api, player, waystone);
            }
        });
    }

    private static boolean mayUse(Player player, Waystone waystone) {
        return waystone.isPublic() || waystone.isOwner(player.getUniqueId());
    }

    private static void toggle(WaystoneApi api, Player player, Waystone waystone) {
        Visibility wanted = waystone.visibility().toggled();
        api.waystones().update(waystone.id(), current -> current.withVisibility(wanted));
        api.messages().send(
                player,
                "visibility-changed",
                "name", waystone.name(),
                "visibility", api.messages().text(wanted == Visibility.PUBLIC ? "word-public" : "word-private"));
    }

    private record ToggleButton(WaystoneApi api, Material publicIcon, Material privateIcon) implements MenuButton {

        @Override
        public int column() {
            return 6;
        }

        @Override
        public Optional<ItemStack> icon(Player player, Waystone origin) {
            if (!api.access().may(player, Permissions.VISIBILITY, origin)) {
                return Optional.empty();
            }
            String key = origin.isPublic() ? "menu-public" : "menu-private";
            return Optional.of(Icons.create(
                    origin.isPublic() ? publicIcon : privateIcon,
                    api.messages().text(key),
                    List.of(api.messages().text(key + "-hint"))));
        }

        @Override
        public void click(Player player, Waystone origin) {
            toggle(api, player, origin);
        }
    }
}
