package io.github.dokriseum.waystone.core;

import io.github.dokriseum.waystone.model.BlockPos;
import io.github.dokriseum.waystone.model.ChunkPos;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Tag;
import org.bukkit.block.Block;

/** Alle Wegschreine im Arbeitsspeicher, auffindbar über Kennung, Block und Chunk. */
public final class WaystoneRegistry {

    private final Map<UUID, Waystone> byId = new LinkedHashMap<>();
    private final Map<BlockPos, UUID> byBase = new HashMap<>();
    private final Map<BlockPos, UUID> bySign = new HashMap<>();
    private final Map<ChunkPos, Set<UUID>> byChunk = new HashMap<>();

    public Collection<Waystone> all() {
        return List.copyOf(byId.values());
    }

    public Optional<Waystone> byId(UUID id) {
        return Optional.ofNullable(byId.get(id));
    }

    /** Der Wegschrein aus diesem Block, egal ob oben oder unten. Das Schild zählt nicht dazu. */
    public Optional<Waystone> at(Block block) {
        BlockPos pos = BlockPos.of(block);
        UUID id = byBase.getOrDefault(pos, byBase.get(pos.below()));
        return Optional.ofNullable(id).map(byId::get);
    }

    public Optional<Waystone> bySign(Block sign) {
        return Optional.ofNullable(bySign.get(BlockPos.of(sign))).map(byId::get);
    }

    /**
     * Der Wegschrein, der Schaden nimmt, wenn dieser Block verschwindet. Dazu gehören seine beiden
     * Blöcke, sein Schild und der Boden unter einem stehenden Schild.
     */
    public Optional<Waystone> dependingOn(Block block) {
        return at(block).or(() -> bySign(block)).or(() -> {
            Block above = block.getRelative(0, 1, 0);
            return Tag.STANDING_SIGNS.isTagged(above.getType()) ? bySign(above) : Optional.empty();
        });
    }

    public List<Waystone> inChunk(ChunkPos chunk) {
        return byChunk.getOrDefault(chunk, Set.of()).stream().map(byId::get).toList();
    }

    public List<Waystone> ownedBy(UUID ownerId) {
        return byId.values().stream().filter(waystone -> waystone.isOwner(ownerId)).toList();
    }

    /** Fügt einen Wegschrein hinzu oder ersetzt seine alte Fassung. */
    void put(Waystone waystone) {
        Waystone previous = byId.put(waystone.id(), waystone);
        if (previous != null && previous.hasSign()) {
            bySign.remove(previous.sign(), waystone.id());
        }
        if (waystone.hasSign()) {
            bySign.put(waystone.sign(), waystone.id());
        }
        byBase.put(waystone.pos(), waystone.id());
        byChunk.computeIfAbsent(waystone.pos().chunk(), key -> new LinkedHashSet<>()).add(waystone.id());
    }

    void remove(Waystone waystone) {
        byId.remove(waystone.id());
        byBase.remove(waystone.pos(), waystone.id());
        if (waystone.hasSign()) {
            bySign.remove(waystone.sign(), waystone.id());
        }
        byChunk.computeIfPresent(waystone.pos().chunk(), (key, ids) -> {
            ids.remove(waystone.id());
            return ids.isEmpty() ? null : ids;
        });
    }
}
