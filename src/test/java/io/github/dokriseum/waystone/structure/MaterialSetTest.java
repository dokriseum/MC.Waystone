package io.github.dokriseum.waystone.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class MaterialSetTest {

    private final List<String> problems = new ArrayList<>();

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private MaterialSet parse(String... entries) {
        return MaterialSet.parse(List.of(entries), problems::add);
    }

    @Test
    void readsNamesInAnySpelling() {
        MaterialSet set = parse("stone", "minecraft:granite");
        assertTrue(set.contains(Material.STONE));
        assertTrue(set.contains(Material.GRANITE));
        assertEquals(2, set.size());
    }

    @Test
    void readsPatternsTagsAndExceptions() {
        MaterialSet set = parse("!MOSSY_STONE_BRICKS", "#stone_bricks", "*_WOOL");
        assertTrue(set.contains(Material.STONE_BRICKS));
        assertTrue(set.contains(Material.RED_WOOL));
        assertFalse(set.contains(Material.MOSSY_STONE_BRICKS));
        assertFalse(set.contains(Material.STONE));
        assertTrue(problems.isEmpty());
    }

    @Test
    void reportsUnknownEntriesAndItemsThatAreNoBlocks() {
        assertTrue(parse("QUATSCH", "#quatsch", "*QUATSCH*", "DIAMOND").isEmpty());
        assertEquals(4, problems.size());
    }
}
