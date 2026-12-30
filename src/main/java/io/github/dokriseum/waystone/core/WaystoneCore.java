package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.api.AccessFilter;
import io.github.dokriseum.waystone.api.CostType;
import io.github.dokriseum.waystone.api.ExtensionPoint;
import io.github.dokriseum.waystone.api.InteractionHandler;
import io.github.dokriseum.waystone.api.MenuButton;
import io.github.dokriseum.waystone.api.SubCommand;
import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.cost.ItemCost;
import io.github.dokriseum.waystone.cost.XpCost;
import io.github.dokriseum.waystone.menu.MenuListener;
import io.github.dokriseum.waystone.model.Waystone;
import io.github.dokriseum.waystone.storage.WaystoneStorage;
import io.github.dokriseum.waystone.structure.Blueprints;
import io.github.dokriseum.waystone.teleport.TeleportService;
import java.io.IOException;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/** Baut den Kern zusammen und hält ihn am Laufen. Was darüber hinausgeht, steckt in Modulen. */
public final class WaystoneCore implements WaystoneApi {

    private final Plugin plugin;
    private final WaystoneStorage storage;
    private final DelayedSave saver;

    private final ExtensionPoint<TeleportRule> teleportRules = new ExtensionPoint<>();
    private final ExtensionPoint<AccessFilter> accessFilters = new ExtensionPoint<>();
    private final ExtensionPoint<Predicate<Waystone>> readiness = new ExtensionPoint<>();
    private final ExtensionPoint<InteractionHandler> interactionHandlers = new ExtensionPoint<>();
    private final ExtensionPoint<MenuButton> menuButtons = new ExtensionPoint<>();
    private final ExtensionPoint<MenuButton> settingButtons = new ExtensionPoint<>();
    private final ExtensionPoint<SubCommand> subCommands = new ExtensionPoint<>();
    private final ExtensionPoint<CostType> costTypes = new ExtensionPoint<>();

    private final Messages messages = new Messages();
    private final WorldStyles worlds = new WorldStyles();
    private final Blueprints blueprints = new Blueprints();
    private final WaystoneRegistry registry = new WaystoneRegistry();
    private final NamePolicy names = new NamePolicy(registry, messages);
    private final AccessService access = new AccessService(registry, accessFilters, readiness);
    private final WaystoneService waystones;
    private final TeleportService teleports;
    private final InteractionListener interactions;
    private final ModuleManager modules;

    public WaystoneCore(Plugin plugin, WaystoneStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
        this.saver = new DelayedSave(plugin, () -> storage.save(registry.all()));
        this.waystones = new WaystoneService(plugin, registry, blueprints, saver::request);
        this.teleports = new TeleportService(
                plugin, registry, waystones, access, messages, teleportRules, costTypes);
        this.interactions = new InteractionListener(registry, waystones, messages, interactionHandlers);
        this.modules = new ModuleManager(this, plugin.getLogger());
        costTypes.register(100, XpCost.type(messages));
        costTypes.register(200, ItemCost.type(messages));
    }

    /** @throws IOException wenn die gespeicherten Wegschreine unlesbar sind */
    public void start(ConfigReader config, List<WaystoneModule> builtInModules) throws IOException {
        storage.load().forEach(registry::put);
        builtInModules.forEach(module -> modules.register(plugin, module));
        applyConfig(config);
        listen(new IntegrityListener(plugin, registry, waystones));
        listen(interactions);
        listen(teleports);
        listen(new MenuListener());
        listen(modules);
    }

    /** Übernimmt neue Einstellungen im laufenden Betrieb. */
    public void reload(ConfigReader config) {
        MenuListener.closeAll(plugin.getServer());
        modules.disableAll();
        applyConfig(config);
    }

    public void stop() {
        MenuListener.closeAll(plugin.getServer());
        teleports.cancelAll();
        modules.disableAll();
        saver.flush();
        storage.close();
    }

    private void applyConfig(ConfigReader config) {
        messages.configure(config.section("messages"));
        worlds.configure(config.section("worlds"));
        blueprints.configure(config.section("structures"));
        names.configure(config.section("naming"));
        interactions.configure(config.section("interaction"));
        teleports.configure(config.section("teleport"));
        saver.setDelaySeconds(config.section("storage").integer("save-delay-seconds", 1, 300));
        modules.enableAll(config);
    }

    private void listen(Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    @Override
    public void registerModule(Plugin owner, WaystoneModule module) {
        modules.register(owner, module);
    }

    @Override
    public void unregisterModule(WaystoneModule module) {
        modules.unregister(module);
    }

    @Override
    public WaystoneRegistry registry() {
        return registry;
    }

    @Override
    public WaystoneService waystones() {
        return waystones;
    }

    @Override
    public AccessService access() {
        return access;
    }

    @Override
    public TeleportService teleports() {
        return teleports;
    }

    @Override
    public Blueprints blueprints() {
        return blueprints;
    }

    @Override
    public NamePolicy names() {
        return names;
    }

    @Override
    public WorldStyles worlds() {
        return worlds;
    }

    @Override
    public ExtensionPoint<Predicate<Waystone>> readiness() {
        return readiness;
    }

    @Override
    public ExtensionPoint<MenuButton> settingButtons() {
        return settingButtons;
    }

    @Override
    public Messages messages() {
        return messages;
    }

    @Override
    public ExtensionPoint<TeleportRule> teleportRules() {
        return teleportRules;
    }

    @Override
    public ExtensionPoint<AccessFilter> accessFilters() {
        return accessFilters;
    }

    @Override
    public ExtensionPoint<InteractionHandler> interactionHandlers() {
        return interactionHandlers;
    }

    @Override
    public ExtensionPoint<MenuButton> menuButtons() {
        return menuButtons;
    }

    @Override
    public ExtensionPoint<SubCommand> subCommands() {
        return subCommands;
    }

    @Override
    public ExtensionPoint<CostType> costTypes() {
        return costTypes;
    }
}
