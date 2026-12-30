package io.github.dokriseum.waystone.core;

import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/** Fasst viele Änderungen kurz hintereinander zu einem einzigen Speichern zusammen. */
public final class DelayedSave {

    private final Plugin plugin;
    private final Runnable save;
    private long delayTicks = 100;
    private BukkitTask pending;

    public DelayedSave(Plugin plugin, Runnable save) {
        this.plugin = plugin;
        this.save = save;
    }

    public void setDelaySeconds(int seconds) {
        delayTicks = seconds * 20L;
    }

    /** Es gibt etwas Neues zu speichern. */
    public void request() {
        if (pending == null) {
            pending = plugin.getServer().getScheduler().runTaskLater(plugin, this::flush, delayTicks);
        }
    }

    /** Speichert sofort, falls noch etwas aussteht. */
    public void flush() {
        if (pending != null) {
            pending.cancel();
            pending = null;
            save.run();
        }
    }
}
