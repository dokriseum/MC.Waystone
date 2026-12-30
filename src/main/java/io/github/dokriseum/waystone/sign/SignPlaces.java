package io.github.dokriseum.waystone.sign;

import io.github.dokriseum.waystone.core.WaystoneRegistry;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.WallSign;

/** Wo ein Schild stehen muss, damit es zu einem Wegschrein gehört. */
public final class SignPlaces {

    private static final List<BlockFace> SIDES =
            List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);

    private SignPlaces() {}

    /** Der Wegschrein ohne Schild, zu dem dieses Schild passt. */
    public static Optional<Waystone> waystoneFor(Block sign, WaystoneRegistry registry) {
        return SIDES.stream()
                .map(sign::getRelative)
                .filter(base -> belongsTo(sign, base))
                .flatMap(base -> registry.at(base).stream().filter(waystone -> waystone.pos().isAt(base)))
                .filter(waystone -> !waystone.hasSign())
                .findFirst();
    }

    /** Alle Schilder, die an diesem unteren Block hängen oder direkt daneben stehen. */
    public static Stream<Block> signsAt(Block base) {
        return SIDES.stream().map(base::getRelative).filter(sign -> belongsTo(sign, base));
    }

    /** Ein Wandschild muss am Stein selbst hängen, ein stehendes Schild nur daneben stehen. */
    private static boolean belongsTo(Block sign, Block base) {
        if (sign.getBlockData() instanceof WallSign wallSign) {
            return sign.getRelative(wallSign.getFacing().getOppositeFace()).equals(base);
        }
        return Tag.STANDING_SIGNS.isTagged(sign.getType());
    }
}
