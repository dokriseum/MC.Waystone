package io.github.dokriseum.waystone.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Eine YAML-Datei, die im Hintergrund geschrieben wird.
 *
 * <p>Geschrieben wird zuerst in eine Nebendatei, die danach die alte ersetzt. Stürzt der Server mitten
 * im Schreiben ab, bleibt die alte Datei heil.
 */
public final class YamlFile {

    private final Path path;
    private final Logger logger;
    private final ExecutorService writer;

    public YamlFile(Path path, Logger logger) {
        this.path = path;
        this.logger = logger;
        this.writer = Executors.newSingleThreadExecutor(
                Thread.ofPlatform().name("waystone-" + path.getFileName()).factory());
    }

    public YamlConfiguration read() throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        if (Files.exists(path)) {
            try {
                yaml.loadFromString(Files.readString(path, StandardCharsets.UTF_8));
            } catch (InvalidConfigurationException e) {
                throw new IOException(path + " ist beschädigt: " + e.getMessage(), e);
            }
        }
        return yaml;
    }

    public void write(YamlConfiguration yaml) {
        String content = yaml.saveToString();
        writer.execute(() -> replace(content));
    }

    /** Legt eine Kopie der Datei daneben ab, damit beim nächsten Speichern nichts verloren geht. */
    public Path backup() throws IOException {
        Path copy = path.resolveSibling(path.getFileName() + ".kaputt-" + System.currentTimeMillis());
        return Files.copy(path, copy);
    }

    public void close() {
        writer.shutdown();
        try {
            if (!writer.awaitTermination(30, TimeUnit.SECONDS)) {
                logger.severe(path + " konnte nicht rechtzeitig gespeichert werden.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void replace(String content) {
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(temporary, content, StandardCharsets.UTF_8);
            try {
                Files.move(
                        temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            logger.log(Level.SEVERE, path + " konnte nicht gespeichert werden.", e);
        }
    }
}
