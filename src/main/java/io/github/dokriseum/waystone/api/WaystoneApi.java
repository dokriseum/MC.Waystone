package io.github.dokriseum.waystone.api;

import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.AccessService;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.WaystoneRegistry;
import io.github.dokriseum.waystone.core.WaystoneService;
import io.github.dokriseum.waystone.structure.Blueprints;
import io.github.dokriseum.waystone.teleport.TeleportService;
import org.bukkit.plugin.Plugin;

/**
 * Einstieg für Module und fremde Plugins.
 *
 * <pre>{@code
 * WaystoneApi api = Bukkit.getServicesManager().load(WaystoneApi.class);
 * api.registerModule(this, new MyModule());
 * }</pre>
 */
public interface WaystoneApi {

    /** Meldet ein Modul an und schaltet es sofort ein. */
    void registerModule(Plugin owner, WaystoneModule module);

    /** Schaltet ein Modul ab und vergisst es. */
    void unregisterModule(WaystoneModule module);

    WaystoneRegistry registry();

    WaystoneService waystones();

    AccessService access();

    TeleportService teleports();

    Blueprints blueprints();

    NamePolicy names();

    Messages messages();

    ExtensionPoint<TeleportRule> teleportRules();

    ExtensionPoint<AccessFilter> accessFilters();

    ExtensionPoint<InteractionHandler> interactionHandlers();

    ExtensionPoint<MenuButton> menuButtons();

    ExtensionPoint<SubCommand> subCommands();

    ExtensionPoint<CostType> costTypes();
}
