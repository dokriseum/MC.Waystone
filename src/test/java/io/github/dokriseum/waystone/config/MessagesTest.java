package io.github.dokriseum.waystone.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MessagesTest {

    private final Messages messages = new Messages();

    @Test
    void translatesColors() {
        assertEquals("§aHallo", Text.color("&aHallo"));
        assertEquals("§x§f§f§8§8§0§0Hallo", Text.color("&#ff8800Hallo"));
        assertEquals("Salz & Pfeffer", Text.color("Salz & Pfeffer"));
    }

    @Test
    void valuesCannotInjectColorsOrPlaceholders() {
        assertEquals(
                "§b&c{owner}$1 von Anna",
                messages.format("&b{name} von {owner}", "name", "&c{owner}$1", "owner", "Anna"));
    }

    @Test
    void unknownPlaceholdersStayVisible() {
        assertEquals("{quatsch}", messages.format("{quatsch}"));
    }

    @Test
    void sanitizesNames() {
        assertEquals("Burg am See", Text.sanitize("  §cBurg \n  am\tSee§ "));
    }
}
