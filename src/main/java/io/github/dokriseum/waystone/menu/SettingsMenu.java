package io.github.dokriseum.waystone.menu;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.model.Waystone;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Einstellungen eines Wegschreins. Die Knöpfe hängen die Module ein. */
public final class SettingsMenu extends ClickMenu {

    private static final int ROWS = 3;
    private static final int BUTTON_ROW = 1;

    public SettingsMenu(Plugin plugin, WaystoneApi api, Player player, Waystone waystone) {
        super(plugin, api, player, waystone, ROWS, api.messages().text("settings-title", "name", waystone.name()));
    }

    @Override
    protected void draw(Waystone waystone) {
        drawButtons(api.settingButtons().all(), BUTTON_ROW * COLUMNS, waystone);
    }
}
