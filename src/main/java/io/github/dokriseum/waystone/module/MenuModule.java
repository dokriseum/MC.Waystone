package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.menu.MenuSettings;
import io.github.dokriseum.waystone.menu.WaystoneMenu;

/** Öffnet beim Rechtsklick das Kistenmenü mit den Zielen. */
public final class MenuModule implements WaystoneModule {

    @Override
    public String id() {
        return "menu";
    }

    @Override
    public void enable(ModuleContext context) {
        if (!context.config().bool("enabled")) {
            return;
        }
        MenuSettings settings = MenuSettings.read(context.config());
        context.extend(context.api().interactionHandlers(), InteractionOrder.MENU, (player, waystone, item) -> {
            new WaystoneMenu(context.plugin(), context.api(), settings, player, waystone).open();
            return true;
        });
    }
}
