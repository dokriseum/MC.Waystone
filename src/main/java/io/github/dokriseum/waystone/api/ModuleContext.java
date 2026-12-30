package io.github.dokriseum.waystone.api;

import io.github.dokriseum.waystone.config.ConfigReader;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.logging.Level;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/** Zugang eines Moduls zum Rest des Plugins. Merkt sich alles, was später aufzuräumen ist. */
public final class ModuleContext {

    private final Plugin plugin;
    private final WaystoneApi api;
    private final ConfigReader config;
    private final Deque<Runnable> cleanups = new ArrayDeque<>();

    /** @param plugin das Plugin, dem das Modul gehört */
    public ModuleContext(Plugin plugin, WaystoneApi api, ConfigReader config) {
        this.plugin = plugin;
        this.api = api;
        this.config = config;
    }

    public Plugin plugin() {
        return plugin;
    }

    public WaystoneApi api() {
        return api;
    }

    /** Der Abschnitt der config.yml, der so heißt wie das Modul. */
    public ConfigReader config() {
        return config;
    }

    public void listen(Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        onDisable(() -> HandlerList.unregisterAll(listener));
    }

    /** Wiederholt eine Aufgabe alle {@code ticks} Ticks (20 Ticks sind eine Sekunde). */
    public void repeat(long ticks, Runnable action) {
        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, action, ticks, ticks);
        onDisable(task::cancel);
    }

    /** Hängt einen Baustein ein. Kleinere Ordnungszahlen kommen zuerst dran. */
    public <T> void extend(ExtensionPoint<T> point, int order, T extension) {
        onDisable(point.register(order, extension));
    }

    /** Läuft beim Abschalten des Moduls, das zuletzt Angemeldete zuerst. */
    public void onDisable(Runnable cleanup) {
        cleanups.push(cleanup);
    }

    /** Räumt auf. Wird vom Plugin aufgerufen, nicht von den Modulen. */
    public void close() {
        while (!cleanups.isEmpty()) {
            try {
                cleanups.pop().run();
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "Ein Teil eines Moduls lässt sich nicht aufräumen.", e);
            }
        }
    }
}
