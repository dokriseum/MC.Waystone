package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.api.event.WaystoneCreatedEvent;
import io.github.dokriseum.waystone.api.event.WaystoneRemovedEvent;
import io.github.dokriseum.waystone.api.event.WaystoneTeleportedEvent;
import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.Locale;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/** Geräusche und Partikel. */
public final class EffectsModule implements WaystoneModule {

    @Override
    public String id() {
        return "effects";
    }

    @Override
    public void enable(ModuleContext context) {
        ConfigReader config = context.config();
        if (!config.bool("enabled")) {
            return;
        }
        context.listen(new EffectListener(
                Effect.read(config.section("create")),
                Effect.read(config.section("remove")),
                Effect.read(config.section("depart")),
                Effect.read(config.section("arrive"))));

        ConfigReader ambientConfig = config.section("ambient");
        Effect ambient = new Effect(
                null, 0, 0, Effect.readParticle(ambientConfig), ambientConfig.integer("particle-count", 0, 1000));
        int interval = ambientConfig.integer("interval-ticks", 5);
        if (ambient.particle() != null && ambient.count() > 0) {
            context.repeat(interval, () -> context.api().registry().all().stream()
                    .filter(waystone -> waystone.pos().isLoaded() && context.api().access().isReady(waystone))
                    .forEach(waystone -> play(ambient, waystone)));
        }
    }

    private static void play(Effect effect, Waystone waystone) {
        waystone.pos().above(1.5).ifPresent(effect::play);
    }

    /** Geräusch und Partikel dürfen {@code null} sein, dann entfallen sie. */
    private record Effect(String sound, float volume, float pitch, Particle particle, int count) {

        static Effect read(ConfigReader config) {
            return new Effect(
                    readSound(config),
                    (float) config.decimal("volume", 0, 10),
                    (float) config.decimal("pitch", 0.5, 2),
                    readParticle(config),
                    config.integer("particle-count", 0, 1000));
        }

        static String readSound(ConfigReader config) {
            String name = config.string("sound").trim().toLowerCase(Locale.ROOT);
            if (name.isEmpty()) {
                return null;
            }
            if (NamespacedKey.fromString(name) == null) {
                config.warn("sound", "'" + name + "' ist kein gültiger Geräuschname");
                return null;
            }
            return name;
        }

        static Particle readParticle(ConfigReader config) {
            String name = config.string("particle").trim().toUpperCase(Locale.ROOT).replace("MINECRAFT:", "");
            if (name.isEmpty()) {
                return null;
            }
            for (Particle particle : Particle.values()) {
                if (particle.name().equals(name)) {
                    if (particle.getDataType() == Void.class) {
                        return particle;
                    }
                    config.warn("particle", "'" + name + "' braucht zusätzliche Angaben und geht hier nicht");
                    return null;
                }
            }
            config.warn("particle", "die Partikel '" + name + "' gibt es nicht");
            return null;
        }

        void play(Location location) {
            World world = location.getWorld();
            if (sound != null && volume > 0) {
                world.playSound(location, sound, SoundCategory.BLOCKS, volume, pitch);
            }
            if (particle != null && count > 0) {
                world.spawnParticle(particle, location, count, 0.4, 0.5, 0.4, 0.05);
            }
        }
    }

    private record EffectListener(Effect create, Effect remove, Effect depart, Effect arrive) implements Listener {

        @EventHandler(priority = EventPriority.MONITOR)
        public void onCreated(WaystoneCreatedEvent event) {
            EffectsModule.play(create, event.getWaystone());
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onRemoved(WaystoneRemovedEvent event) {
            EffectsModule.play(remove, event.getWaystone());
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onTeleported(WaystoneTeleportedEvent event) {
            depart.play(event.getFrom().clone().add(0, 1, 0));
            arrive.play(event.getTo().clone().add(0, 1, 0));
        }
    }
}
