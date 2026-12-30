package io.github.dokriseum.waystone.teleport;

import io.github.dokriseum.waystone.config.ConfigReader;
import io.github.dokriseum.waystone.model.Waystone;
import io.github.dokriseum.waystone.structure.MaterialSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

/** Sucht neben einem Wegschrein einen Platz zum Ankommen, Abschnitt {@code teleport.safe-spot}. */
public final class SafeSpotFinder {

    private record Offset(int x, int y, int z) {
        int horizontal() {
            return x * x + z * z;
        }
    }

    private final List<Offset> offsets;
    private final boolean required;
    private final MaterialSet avoid;

    public SafeSpotFinder(ConfigReader config) {
        this.offsets = offsets(config.integer("radius", 1, 8));
        this.required = config.bool("required");
        this.avoid = config.blocks("avoid");
    }

    /** @return leer, wenn es keinen sicheren Platz gibt und einer nötig ist */
    public Optional<Location> find(Waystone waystone) {
        Optional<Block> base = waystone.pos().block();
        if (base.isEmpty()) {
            return Optional.empty();
        }
        for (Offset offset : offsets) {
            Block feet = base.get().getRelative(offset.x(), offset.y(), offset.z());
            if (isSafe(feet)) {
                return Optional.of(facing(feet, base.get()));
            }
        }
        return required
                ? Optional.empty()
                : waystone.pos().above(1);
    }

    private boolean isSafe(Block feet) {
        World world = feet.getWorld();
        Block floor = feet.getRelative(0, -1, 0);
        return floor.getY() >= world.getMinHeight()
                && isSolid(floor)
                && isFree(feet)
                && isFree(feet.getRelative(0, 1, 0))
                && world.getWorldBorder().isInside(center(feet));
    }

    private boolean isSolid(Block block) {
        return !block.isPassable() && !block.isLiquid() && !avoid.contains(block.getType());
    }

    private boolean isFree(Block block) {
        return block.isPassable() && !block.isLiquid() && !avoid.contains(block.getType());
    }

    private static Location center(Block block) {
        return new Location(block.getWorld(), block.getX() + 0.5, block.getY(), block.getZ() + 0.5);
    }

    /** Wer ankommt, schaut den Wegschrein an. */
    private static Location facing(Block feet, Block base) {
        Location location = center(feet);
        location.setDirection(center(base).subtract(location).toVector().setY(0));
        return location;
    }

    /** Das nächste Feld zuerst, die Säule des Wegschreins selbst ausgenommen. */
    private static List<Offset> offsets(int radius) {
        List<Offset> result = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = -1; y <= 2; y++) {
                    if (x != 0 || z != 0) {
                        result.add(new Offset(x, y, z));
                    }
                }
            }
        }
        result.sort(Comparator.comparingInt(Offset::horizontal).thenComparingInt(offset -> Math.abs(offset.y())));
        return List.copyOf(result);
    }
}
