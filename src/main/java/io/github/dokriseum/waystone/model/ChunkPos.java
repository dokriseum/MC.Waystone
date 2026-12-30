package io.github.dokriseum.waystone.model;

import java.util.UUID;
import org.bukkit.Chunk;

/** Position eines Chunks. Schlüssel für die Suche nach Wegschreinen in einem Chunk. */
public record ChunkPos(UUID worldId, int x, int z) {

    public static ChunkPos of(Chunk chunk) {
        return new ChunkPos(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
    }
}
