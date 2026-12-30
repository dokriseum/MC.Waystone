package io.github.dokriseum.waystone.model;

import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Position eines Blocks, unabhängig davon, ob die Welt gerade geladen ist. */
public record BlockPos(UUID worldId, int x, int y, int z) {

    public static BlockPos of(Block block) {
        return new BlockPos(block.getWorld().getUID(), block.getX(), block.getY(), block.getZ());
    }

    public BlockPos below() {
        return new BlockPos(worldId, x, y - 1, z);
    }

    public boolean isAt(Block block) {
        return x == block.getX()
                && y == block.getY()
                && z == block.getZ()
                && worldId.equals(block.getWorld().getUID());
    }

    public ChunkPos chunk() {
        return new ChunkPos(worldId, x >> 4, z >> 4);
    }

    public Optional<World> world() {
        return Optional.ofNullable(Bukkit.getWorld(worldId));
    }

    /** Der Block selbst. Lädt den Chunk, falls nötig. */
    public Optional<Block> block() {
        return world().map(world -> world.getBlockAt(x, y, z));
    }

    /** Punkt über der Mitte des Blocks. {@code height} zählt ab seiner Unterseite. */
    public Optional<Location> above(double height) {
        return world().map(world -> new Location(world, x + 0.5, y + height, z + 0.5));
    }

    public boolean isLoaded() {
        return world().map(world -> world.isChunkLoaded(x >> 4, z >> 4)).orElse(false);
    }

    /** Entfernung in Blöcken. Nur sinnvoll, wenn beide Positionen in derselben Welt liegen. */
    public double distance(BlockPos other) {
        double dx = (double) x - other.x;
        double dy = (double) y - other.y;
        double dz = (double) z - other.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public boolean sameWorld(BlockPos other) {
        return worldId.equals(other.worldId);
    }
}
