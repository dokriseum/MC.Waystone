package io.github.dokriseum.waystone.storage;

import io.github.dokriseum.waystone.model.BlockPos;
import io.github.dokriseum.waystone.model.Scope;
import io.github.dokriseum.waystone.model.Visibility;
import io.github.dokriseum.waystone.model.Waystone;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Speichert die Wegschreine in der Datei waystones.yml. */
public final class YamlWaystoneStorage implements WaystoneStorage {

    private static final String ROOT = "waystones";

    private final YamlFile file;
    private final Logger logger;

    public YamlWaystoneStorage(Path path, Logger logger) {
        this.file = new YamlFile(path, logger);
        this.logger = logger;
    }

    @Override
    public List<Waystone> load() throws IOException {
        ConfigurationSection root = file.read().getConfigurationSection(ROOT);
        if (root == null) {
            return List.of();
        }
        List<Waystone> waystones = new ArrayList<>();
        int broken = 0;
        for (String id : root.getKeys(false)) {
            try {
                waystones.add(read(id, root.getConfigurationSection(id)));
            } catch (RuntimeException e) {
                broken++;
                logger.warning("Wegschrein " + id + " ist unlesbar und wird übersprungen: " + e.getMessage());
            }
        }
        if (broken > 0) {
            logger.warning("Sicherheitskopie mit allen Einträgen: " + file.backup());
        }
        return waystones;
    }

    @Override
    public void save(Collection<Waystone> waystones) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "Hier merkt sich das Plugin alle Wegschreine. Bitte nur bei gestopptem Server ändern."));
        for (Waystone waystone : waystones) {
            write(yaml.createSection(ROOT + "." + waystone.id()), waystone);
        }
        file.write(yaml);
    }

    @Override
    public void close() {
        file.close();
    }

    private static void write(ConfigurationSection section, Waystone waystone) {
        section.set("name", waystone.name());
        section.set("owner", waystone.ownerId().toString());
        section.set("owner-name", waystone.ownerName());
        section.set("world", waystone.pos().worldId().toString());
        section.set("world-name", waystone.worldName());
        section.set("x", waystone.pos().x());
        section.set("y", waystone.pos().y());
        section.set("z", waystone.pos().z());
        section.set("base", waystone.base().name());
        section.set("activator", waystone.activator().name());
        section.set("visibility", waystone.visibility().name());
        section.set("scope", waystone.scope().name());
        if (waystone.hasSign()) {
            section.set("sign.x", waystone.sign().x());
            section.set("sign.y", waystone.sign().y());
            section.set("sign.z", waystone.sign().z());
        }
        section.set("created", waystone.createdAt());
    }

    private static Waystone read(String id, ConfigurationSection section) {
        if (section == null) {
            throw new IllegalArgumentException("der Eintrag ist leer");
        }
        BlockPos pos = new BlockPos(
                UUID.fromString(text(section, "world")),
                number(section, "x"),
                number(section, "y"),
                number(section, "z"));
        return new Waystone(
                UUID.fromString(id),
                text(section, "name"),
                UUID.fromString(text(section, "owner")),
                text(section, "owner-name"),
                pos,
                text(section, "world-name"),
                material(section, "base"),
                material(section, "activator"),
                Visibility.valueOf(text(section, "visibility")),
                // Vor Version 1.1 gab es weder Reichweite noch Schild.
                Scope.valueOf(section.getString("scope", Scope.GLOBAL.name())),
                sign(section, pos.worldId()),
                section.getLong("created"));
    }

    private static BlockPos sign(ConfigurationSection section, UUID worldId) {
        ConfigurationSection sign = section.getConfigurationSection("sign");
        return sign == null
                ? null
                : new BlockPos(worldId, number(sign, "x"), number(sign, "y"), number(sign, "z"));
    }

    private static String text(ConfigurationSection section, String key) {
        String value = section.getString(key);
        if (value == null) {
            throw new IllegalArgumentException(key + " fehlt");
        }
        return value;
    }

    private static int number(ConfigurationSection section, String key) {
        if (!section.isInt(key)) {
            throw new IllegalArgumentException(key + " ist keine ganze Zahl");
        }
        return section.getInt(key);
    }

    private static Material material(ConfigurationSection section, String key) {
        Material material = Material.matchMaterial(text(section, key));
        if (material == null) {
            throw new IllegalArgumentException("unbekannter Block in " + key);
        }
        return material;
    }
}
