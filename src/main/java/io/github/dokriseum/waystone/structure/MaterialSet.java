package io.github.dokriseum.waystone.structure;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;

/** Eine Menge von Blöcken aus der Konfiguration. */
public final class MaterialSet {

    private final Set<Material> materials;

    private MaterialSet(Set<Material> materials) {
        this.materials = Set.copyOf(materials);
    }

    /**
     * Liest Einträge wie {@code STONE}, {@code *_BRICKS}, {@code #stone_bricks} und {@code !STONE}.
     * Ausnahmen mit {@code !} gelten unabhängig von ihrer Position in der Liste.
     */
    public static MaterialSet parse(List<String> entries, Consumer<String> problems) {
        Set<Material> included = new HashSet<>();
        Set<Material> excluded = new HashSet<>();
        for (String entry : entries) {
            String text = entry.trim();
            boolean exclude = text.startsWith("!");
            Set<Material> found = resolve(exclude ? text.substring(1).trim() : text);
            if (found.isEmpty()) {
                problems.accept("den Block '" + entry + "' gibt es nicht");
            }
            (exclude ? excluded : included).addAll(found);
        }
        included.removeAll(excluded);
        return new MaterialSet(included);
    }

    public boolean contains(Material material) {
        return materials.contains(material);
    }

    public boolean isEmpty() {
        return materials.isEmpty();
    }

    public int size() {
        return materials.size();
    }

    private static Set<Material> resolve(String text) {
        if (text.startsWith("#")) {
            return resolveTag(text.substring(1));
        }
        if (text.contains("*")) {
            return resolvePattern(text);
        }
        Material material = Material.matchMaterial(text);
        return material == null || !material.isBlock() ? Set.of() : Set.of(material);
    }

    private static Set<Material> resolveTag(String name) {
        NamespacedKey key = NamespacedKey.fromString(name.toLowerCase(Locale.ROOT));
        Tag<Material> tag = key == null ? null : Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);
        return tag == null ? Set.of() : tag.getValues();
    }

    private static Set<Material> resolvePattern(String text) {
        String name = text.toUpperCase(Locale.ROOT).replace("MINECRAFT:", "");
        Pattern pattern = Pattern.compile(
                Pattern.quote(name).replace("*", "\\E.*\\Q"));
        Set<Material> result = new HashSet<>();
        for (Material material : Material.values()) {
            // Materialien aus der Zeit vor 1.13 heißen LEGACY_... und kommen in keiner Welt vor.
            if (!material.name().startsWith("LEGACY_")
                    && material.isBlock()
                    && !material.isAir()
                    && pattern.matcher(material.name()).matches()) {
                result.add(material);
            }
        }
        return result;
    }
}
