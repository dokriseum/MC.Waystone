package io.github.dokriseum.waystone.structure;

import org.bukkit.Material;

/** Ein Bauplan: welche Blöcke unten und oben erlaubt sind. */
public record Blueprint(String id, MaterialSet base, MaterialSet activator) {

    public boolean matches(Material baseMaterial, Material activatorMaterial) {
        return base.contains(baseMaterial) && activator.contains(activatorMaterial);
    }
}
