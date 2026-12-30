package io.github.dokriseum.waystone.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.dokriseum.waystone.model.BlockPos;
import io.github.dokriseum.waystone.model.Scope;
import io.github.dokriseum.waystone.model.Visibility;
import io.github.dokriseum.waystone.model.Waystone;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

class YamlWaystoneStorageTest {

    @TempDir
    Path folder;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Path file() {
        return folder.resolve("waystones.yml");
    }

    private YamlWaystoneStorage storage() {
        return new YamlWaystoneStorage(file(), Logger.getAnonymousLogger());
    }

    private static Waystone waystone(String name) {
        return new Waystone(
                UUID.randomUUID(), name, UUID.randomUUID(), "Anna",
                new BlockPos(UUID.randomUUID(), -5, 64, 12), "world",
                Material.STONE, Material.REDSTONE_TORCH, Visibility.PRIVATE, Scope.LOCAL, null, 1234567890123L);
    }

    private void save(Waystone... waystones) {
        YamlWaystoneStorage storage = storage();
        storage.save(List.of(waystones));
        storage.close();
    }

    @Test
    void startsEmptyWithoutFile() throws IOException {
        assertTrue(storage().load().isEmpty());
    }

    @Test
    void keepsEverything() throws IOException {
        Waystone first = waystone("Müllers Höhle: \"alt\"");
        Waystone plain = waystone("§aBunt");
        Waystone second = plain.withSign(new BlockPos(plain.pos().worldId(), -5, 64, 13));
        save(first, second);
        assertEquals(List.of(first, second), storage().load());
    }

    @Test
    void readsFilesFromBeforeScopeAndSign() throws IOException {
        Waystone waystone = waystone("Alt");
        save(waystone);
        Files.writeString(file(), Files.readString(file()).replaceFirst("(?m)^ *scope: .*\\R", ""));
        assertEquals(List.of(waystone.withScope(Scope.GLOBAL)), storage().load());
    }

    @Test
    void skipsBrokenEntriesButKeepsACopy() throws IOException {
        Waystone good = waystone("Gut");
        Waystone bad = waystone("Schlecht");
        save(good, bad);
        String broken = Files.readString(file()).replaceFirst("(?s)(Schlecht.*?)x: -5", "$1x: links");
        Files.writeString(file(), broken);

        assertEquals(List.of(good), storage().load());
        try (var files = Files.list(folder)) {
            assertTrue(files.anyMatch(path -> path.getFileName().toString().contains("kaputt")));
        }
    }

    @Test
    void refusesUnreadableFile() throws IOException {
        Files.writeString(file(), "a: [\n\tb");
        assertThrows(IOException.class, () -> storage().load());
    }
}
