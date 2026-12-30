package io.github.dokriseum.waystone.core;

import java.util.List;
import java.util.stream.Stream;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

/** Welche Blöcke ein Kolben verändert. */
public final class PistonReach {

    private PistonReach() {}

    /**
     * Alle bewegten Blöcke und die Felder, in die sie geschoben werden. Dort kann zum Beispiel eine
     * Fackel stehen, die dabei abfällt.
     *
     * @param direction Richtung, in die sich die Blöcke bewegen
     */
    public static List<Block> of(Block piston, List<Block> moved, BlockFace direction) {
        return Stream.concat(
                        Stream.of(piston.getRelative(direction)),
                        moved.stream().flatMap(block -> Stream.of(block, block.getRelative(direction))))
                .distinct()
                .toList();
    }
}
