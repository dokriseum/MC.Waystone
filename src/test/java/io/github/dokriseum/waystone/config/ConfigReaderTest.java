package io.github.dokriseum.waystone.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigReaderTest {

    private enum Mode {
        EASY,
        HARD
    }

    private final List<String> warnings = new ArrayList<>();

    private ConfigReader reader(String user, String defaults) throws Exception {
        YamlConfiguration userYaml = new YamlConfiguration();
        userYaml.loadFromString(user);
        YamlConfiguration defaultYaml = new YamlConfiguration();
        defaultYaml.loadFromString(defaults);
        return new ConfigReader(userYaml, defaultYaml, "", warnings::add);
    }

    @Test
    void validValuesWin() throws Exception {
        ConfigReader config = reader("a: 5\nb: false\nc: hard", "a: 1\nb: true\nc: EASY");
        assertEquals(5, config.integer("a", 0, 10));
        assertEquals(false, config.bool("b"));
        assertEquals(Mode.HARD, config.choice(Mode.class, "c"));
        assertTrue(warnings.isEmpty());
    }

    @Test
    void missingValuesFallBackSilently() throws Exception {
        ConfigReader section = reader("", "teleport:\n  a: 7\n  t: [x, y]").section("teleport");
        assertEquals(7, section.integer("a", 0));
        assertEquals(List.of("x", "y"), section.strings("t"));
        assertTrue(warnings.isEmpty());
    }

    @Test
    void invalidValuesFallBackAndNameThePath() throws Exception {
        ConfigReader section = reader("s:\n  a: viel\n  b: 99\n  c: 1.5\n  d: vielleicht\n  e: x",
                "s:\n  a: 1\n  b: 2\n  c: 3\n  d: true\n  e: HARD").section("s");
        assertEquals(1, section.integer("a", 0));
        assertEquals(2, section.integer("b", 0, 10));
        assertEquals(3, section.integer("c", 0));
        assertTrue(section.bool("d"));
        assertEquals(Mode.HARD, section.choice(Mode.class, "e"));
        assertEquals(5, warnings.size());
        assertTrue(warnings.getFirst().contains("s.a"));
    }

    @Test
    void ownEntriesReplaceTheDefaultEntries() throws Exception {
        String defaults = "structures:\n  stone: {}";
        assertEquals(Set.of("gold"), reader("structures:\n  gold: {}", defaults).section("structures").keys());
        assertEquals(Set.of("stone"), reader("", defaults).section("structures").keys());
    }
}
