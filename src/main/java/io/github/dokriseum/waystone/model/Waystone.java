package io.github.dokriseum.waystone.model;

import java.util.Objects;
import java.util.UUID;
import org.bukkit.Material;

/**
 * Ein Wegschrein. Unveränderlich: Änderungen laufen über
 * {@link io.github.dokriseum.waystone.core.WaystoneService} und erzeugen eine neue Fassung.
 *
 * @param pos       Position des unteren Blocks
 * @param worldName Weltname beim Bauen, nur zur Anzeige und für Menschen, die die Datei lesen
 * @param base      Material des unteren Blocks beim Bauen
 * @param activator Material des oberen Blocks beim Bauen
 * @param sign      Position des Schildes oder {@code null}, wenn noch keines da ist
 */
public record Waystone(
        UUID id,
        String name,
        UUID ownerId,
        String ownerName,
        BlockPos pos,
        String worldName,
        Material base,
        Material activator,
        Visibility visibility,
        Scope scope,
        BlockPos sign,
        long createdAt) {

    public Waystone {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(worldName, "worldName");
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(activator, "activator");
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(scope, "scope");
    }

    public Waystone withName(String newName) {
        return new Waystone(
                id, newName, ownerId, ownerName, pos, worldName, base, activator, visibility, scope, sign, createdAt);
    }

    public Waystone withVisibility(Visibility newVisibility) {
        return new Waystone(
                id, name, ownerId, ownerName, pos, worldName, base, activator, newVisibility, scope, sign, createdAt);
    }

    public Waystone withScope(Scope newScope) {
        return new Waystone(
                id, name, ownerId, ownerName, pos, worldName, base, activator, visibility, newScope, sign, createdAt);
    }

    /** @param newSign Position des Schildes oder {@code null} */
    public Waystone withSign(BlockPos newSign) {
        return new Waystone(
                id, name, ownerId, ownerName, pos, worldName, base, activator, visibility, scope, newSign, createdAt);
    }

    public boolean hasSign() {
        return sign != null;
    }

    public boolean isOwner(UUID playerId) {
        return ownerId.equals(playerId);
    }

    public boolean isPublic() {
        return visibility == Visibility.PUBLIC;
    }
}
