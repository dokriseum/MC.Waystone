package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.config.ConfigReader;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;

/** Schaltet Module ein und aus. Ein fehlerhaftes Modul zieht die anderen nicht mit. */
public final class ModuleManager implements Listener {

    private static final class Slot {
        private final Plugin owner;
        private final WaystoneModule module;
        private ModuleContext context;

        private Slot(Plugin owner, WaystoneModule module) {
            this.owner = owner;
            this.module = module;
        }
    }

    private final WaystoneApi api;
    private final Logger logger;
    private final List<Slot> slots = new ArrayList<>();
    private ConfigReader config;

    public ModuleManager(WaystoneApi api, Logger logger) {
        this.api = api;
        this.logger = logger;
    }

    /** Meldet ein Modul an. Läuft das Plugin schon, wird es sofort eingeschaltet. */
    public void register(Plugin owner, WaystoneModule module) {
        if (slots.stream().anyMatch(slot -> slot.module.id().equals(module.id()))) {
            throw new IllegalArgumentException("Das Modul " + module.id() + " gibt es schon");
        }
        Slot slot = new Slot(owner, module);
        slots.add(slot);
        if (config != null) {
            enable(slot);
        }
    }

    public void unregister(WaystoneModule module) {
        slots.removeIf(slot -> {
            if (slot.module != module) {
                return false;
            }
            disable(slot);
            return true;
        });
    }

    public void enableAll(ConfigReader newConfig) {
        config = newConfig;
        slots.forEach(this::enable);
    }

    public void disableAll() {
        slots.reversed().forEach(this::disable);
        config = null;
    }

    /** Wird ein fremdes Plugin abgeschaltet, gehen seine Module mit. */
    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        List.copyOf(slots).stream()
                .filter(slot -> slot.owner.equals(event.getPlugin()))
                .forEach(slot -> unregister(slot.module));
    }

    private void enable(Slot slot) {
        slot.context = new ModuleContext(slot.owner, api, config.section(slot.module.id()));
        try {
            slot.module.enable(slot.context);
        } catch (RuntimeException | LinkageError e) {
            logger.log(Level.SEVERE, "Das Modul " + slot.module.id() + " startet nicht und bleibt aus.", e);
            disable(slot);
        }
    }

    private void disable(Slot slot) {
        if (slot.context == null) {
            return;
        }
        try {
            slot.context.close();
        } catch (RuntimeException | LinkageError e) {
            logger.log(Level.SEVERE, "Das Modul " + slot.module.id() + " lässt sich nicht sauber beenden.", e);
        }
        slot.context = null;
    }
}
