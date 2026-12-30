package io.github.dokriseum.waystone.api;

import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.AccessService;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.WaystoneRegistry;
import io.github.dokriseum.waystone.core.WaystoneService;
import io.github.dokriseum.waystone.core.WorldStyles;
import io.github.dokriseum.waystone.model.Waystone;
import io.github.dokriseum.waystone.structure.Blueprints;
import io.github.dokriseum.waystone.teleport.TeleportService;
import java.util.function.Predicate;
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

    WorldStyles worlds();

    Messages messages();

    ExtensionPoint<TeleportRule> teleportRules();

    ExtensionPoint<AccessFilter> accessFilters();

    /** Bedingungen, ab wann ein Wegschrein fertig ist. Sie gelten für alle, auch für Admins. */
    ExtensionPoint<Predicate<Waystone>> readiness();

    ExtensionPoint<InteractionHandler> interactionHandlers();

    /** Knöpfe unter der Liste der Ziele. */
    ExtensionPoint<MenuButton> menuButtons();

    /** Knöpfe in den Einstellungen, die sich am Schild öffnen. */
    ExtensionPoint<MenuButton> settingButtons();

    ExtensionPoint<SubCommand> subCommands();

    ExtensionPoint<CostType> costTypes();
}
