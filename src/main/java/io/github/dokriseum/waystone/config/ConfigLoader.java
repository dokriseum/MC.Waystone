package io.github.dokriseum.waystone.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Objects;
import java.util.logging.Level;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Legt die config.yml beim ersten Start an und lädt sie. */
public final class ConfigLoader {

    private static final String FILE_NAME = "config.yml";
    private static final String TEMPLATE_NAME = "config-vorlage.yml";

    private final JavaPlugin plugin;
    private final YamlConfiguration defaults;

    public ConfigLoader(JavaPlugin plugin) {
        this.plugin = plugin;
        this.defaults = loadBundled();
    }

    /**
     * Lädt die Datei von der Festplatte.
     *
     * @throws InvalidConfigurationException bei einem Schreibfehler in der Datei
     */
    public ConfigReader load() throws IOException, InvalidConfigurationException {
        File file = new File(plugin.getDataFolder(), FILE_NAME);
        if (!file.exists()) {
            plugin.saveResource(FILE_NAME, false);
        }
        YamlConfiguration user = new YamlConfiguration();
        user.load(file);
        return new ConfigReader(user, defaults, "", plugin.getLogger()::warning);
    }

    /**
     * Legt die mitgelieferte config.yml als Vorlage daneben. Nach einem Update stehen dort auch die
     * neuen Einträge samt Erklärung, ohne dass die eigene Datei angefasst wird.
     */
    public void updateTemplate() {
        Path template = plugin.getDataFolder().toPath().resolve(TEMPLATE_NAME);
        try (InputStream in = Objects.requireNonNull(plugin.getResource(FILE_NAME), FILE_NAME)) {
            byte[] bundled = in.readAllBytes();
            boolean isUpdate = Files.exists(plugin.getDataFolder().toPath().resolve(FILE_NAME));
            if (Files.exists(template) && Arrays.equals(Files.readAllBytes(template), bundled)) {
                return;
            }
            Files.createDirectories(template.getParent());
            Files.write(template, bundled);
            if (isUpdate) {
                plugin.getLogger().info("Es gibt neue Einstellungen. Sie stehen mit Erklärung in " + TEMPLATE_NAME
                        + ". Was in deiner config.yml fehlt, läuft mit dem Standardwert.");
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, TEMPLATE_NAME + " konnte nicht geschrieben werden.", e);
        }
    }

    /** Nur die mitgelieferten Werte. Notlösung, wenn die Datei beim Start unlesbar ist. */
    public ConfigReader defaultsOnly() {
        return new ConfigReader(null, defaults, "", plugin.getLogger()::warning);
    }

    private YamlConfiguration loadBundled() {
        try (InputStream in = Objects.requireNonNull(plugin.getResource(FILE_NAME), FILE_NAME);
                InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
