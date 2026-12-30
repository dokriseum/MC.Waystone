package io.github.dokriseum.waystone;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.Material;
import org.mockbukkit.mockbukkit.block.BlockMock;
import org.mockbukkit.mockbukkit.world.Coordinate;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Flache Welt, deren Blöcke {@code isPassable} kennen. MockBukkit überspringt den Test sonst still. */
final class TestWorld extends WorldMock {

    private final int groundHeight;
    /** Ohne Startwert, weil schon der Konstruktor von WorldMock Blöcke anlegt. */
    private Map<Coordinate, BlockMock> created;

    TestWorld(int groundHeight) {
        super(Material.DIRT, groundHeight);
        this.groundHeight = groundHeight;
    }

    @Override
    public BlockMock getBlockAt(Coordinate coordinate) {
        return createBlock(coordinate);
    }

    @Override
    public BlockMock getBlockAt(int x, int y, int z) {
        return createBlock(new Coordinate(x, y, z));
    }

    @Override
    public BlockMock createBlock(Coordinate coordinate) {
        if (created == null) {
            created = new HashMap<>();
        }
        return created.computeIfAbsent(coordinate, this::newBlock);
    }

    private BlockMock newBlock(Coordinate coordinate) {
        Material material = coordinate.y <= groundHeight ? Material.DIRT : Material.AIR;
        return new BlockMock(material, new Location(this, coordinate.x, coordinate.y, coordinate.z)) {
            @Override
            public boolean isPassable() {
                return !getType().isSolid();
            }
        };
    }
}
