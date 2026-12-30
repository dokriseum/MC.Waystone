package io.github.dokriseum.waystone;

import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.command.InfoCommand;
import io.github.dokriseum.waystone.command.ListCommand;
import io.github.dokriseum.waystone.command.ReloadCommand;
import io.github.dokriseum.waystone.command.RemoveCommand;
import io.github.dokriseum.waystone.command.RenameCommand;
import io.github.dokriseum.waystone.command.TeleportCommand;
import io.github.dokriseum.waystone.command.WaystoneCommand;
import io.github.dokriseum.waystone.config.ConfigLoader;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.core.WaystoneCore;
import io.github.dokriseum.waystone.module.CreationModule;
import io.github.dokriseum.waystone.module.DiscoveryModule;
import io.github.dokriseum.waystone.module.EffectsModule;
import io.github.dokriseum.waystone.module.HologramModule;
import io.github.dokriseum.waystone.module.MenuModule;
import io.github.dokriseum.waystone.module.ProtectionModule;
import io.github.dokriseum.waystone.module.RenameItemModule;
import io.github.dokriseum.waystone.module.SignModule;
import io.github.dokriseum.waystone.module.TeleportModule;
import io.github.dokriseum.waystone.module.VisibilityModule;
import io.github.dokriseum.waystone.storage.YamlWaystoneStorage;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

/** Einstiegspunkt: verdrahtet Einstellungen, Kern, Module und Befehle. Nicht final, weil MockBukkit davon erbt. */
public class WaystonePlugin extends JavaPlugin {

    private ConfigLoader configLoader;
    private WaystoneCore core;

    /** Hier kommt ein neues Modul hinein. Sein Abschnitt in der config.yml heißt wie seine id. */
    private static List<WaystoneModule> builtInModules() {
        return List.of(
                new SignModule(),
                new CreationModule(),
                new ProtectionModule(),
                new VisibilityModule(),
                new DiscoveryModule(),
                new RenameItemModule(),
                new TeleportModule(),
                new MenuModule(),
                new HologramModule(),
                new EffectsModule());
    }

    @Override
    public void onEnable() {
        configLoader = new ConfigLoader(this);
        configLoader.updateTemplate();
        WaystoneCore starting = new WaystoneCore(
                this, new YamlWaystoneStorage(getDataFolder().toPath().resolve("waystones.yml"), getLogger()));
        try {
            starting.start(loadConfigOrDefaults(), builtInModules());
        } catch (IOException e) {
            // Nicht weiterlaufen: Das nächste Speichern würde die Datei mit einer leeren Liste ersetzen.
            getLogger().log(Level.SEVERE, "waystones.yml ist unlesbar. Das Plugin schaltet sich ab.", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        core = starting;
        registerCommands();
        getServer().getServicesManager().register(WaystoneApi.class, core, this, ServicePriority.Normal);
        getLogger().info("Geladene Wegschreine: " + core.registry().all().size());
    }

    @Override
    public void onDisable() {
        if (core != null) {
            core.stop();
            core = null;
        }
    }

    private void registerCommands() {
        core.subCommands().register(100, new ListCommand(core));
        core.subCommands().register(200, new InfoCommand(core));
        core.subCommands().register(300, new TeleportCommand(core));
        core.subCommands().register(400, new RenameCommand(core));
        core.subCommands().register(500, new RemoveCommand(core));
        core.subCommands().register(900, new ReloadCommand(core.messages(), this::reloadSettings));

        PluginCommand command = Objects.requireNonNull(getCommand("waystone"), "waystone");
        WaystoneCommand executor = new WaystoneCommand(core.messages(), core.subCommands());
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    private ConfigReader loadConfigOrDefaults() {
        try {
            return configLoader.load();
        } catch (IOException | InvalidConfigurationException e) {
            reportUnreadable(e);
            getLogger().severe("Bis dahin gelten die Standardeinstellungen.");
            return configLoader.defaultsOnly();
        }
    }

    /** @return {@code false}, wenn die Datei unlesbar ist und die alten Einstellungen bleiben */
    private boolean reloadSettings() {
        try {
            core.reload(configLoader.load());
            return true;
        } catch (IOException | InvalidConfigurationException e) {
            reportUnreadable(e);
            return false;
        }
    }

    private void reportUnreadable(Exception e) {
        getLogger().severe("Die config.yml ist unlesbar. Meist stimmt eine Einrückung nicht oder es fehlt ein"
                + " Anführungszeichen. Genaue Stelle: " + e.getMessage());
    }
}
