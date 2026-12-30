package io.github.dokriseum.waystone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.menu.WaystoneMenu;
import io.github.dokriseum.waystone.model.Waystone;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Spielt die wichtigsten Abläufe mit dem ganzen Plugin auf einem nachgebauten Server durch. */
class WaystonePluginTest {

    private static final int GROUND = 4;

    private ServerMock server;
    private World world;
    private WaystonePlugin plugin;
    private WaystoneApi api;
    private PlayerMock anna;
    private PlayerMock ben;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        TestWorld testWorld = new TestWorld(GROUND);
        testWorld.setName("world");
        server.addWorld(testWorld);
        world = testWorld;
        plugin = MockBukkit.load(WaystonePlugin.class);
        api = server.getServicesManager().load(WaystoneApi.class);
        anna = player("Anna");
        ben = player("Ben");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerMock player(String name) {
        PlayerMock player = server.addPlayer(name);
        player.setGameMode(GameMode.SURVIVAL);
        player.teleport(new Location(world, 0.5, GROUND + 1, 3.5));
        return player;
    }

    private Optional<Waystone> build(PlayerMock player, int x, Material base) {
        Block stone = world.getBlockAt(x, GROUND + 1, 0);
        stone.setType(base);
        player.simulateBlockPlace(Material.REDSTONE_TORCH, new Location(world, x, GROUND + 2, 0));
        server.getScheduler().performTicks(2);
        return api.registry().at(stone);
    }

    private void rightClick(PlayerMock player, Waystone waystone) {
        Block base = waystone.pos().block().orElseThrow();
        server.getPluginManager().callEvent(new PlayerInteractEvent(
                player,
                Action.RIGHT_CLICK_BLOCK,
                player.getInventory().getItemInMainHand(),
                base,
                BlockFace.SOUTH,
                EquipmentSlot.HAND));
    }

    private void setConfig(String key, Object value) throws Exception {
        Path file = plugin.getDataFolder().toPath().resolve("config.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(file.toFile());
        yaml.set(key, value);
        yaml.save(file.toFile());
        server.dispatchCommand(server.getConsoleSender(), "waystone reload");
    }

    @Test
    void createsAValidDefaultConfig() {
        assertTrue(Files.exists(plugin.getDataFolder().toPath().resolve("config.yml")));
        List<String> problems = new ArrayList<>();
        plugin.getLogger().addHandler(new Handler() {
            @Override
            public void publish(LogRecord entry) {
                if (entry.getLevel().intValue() >= Level.WARNING.intValue()) {
                    problems.add(entry.getMessage());
                }
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
        server.dispatchCommand(server.getConsoleSender(), "waystone reload");
        assertEquals(List.of(), problems);
    }

    @Test
    void torchOnStoneBecomesAWaystone() {
        Waystone waystone = build(anna, 10, Material.STONE).orElseThrow();
        assertEquals("Wegschrein 1", waystone.name());
        assertTrue(waystone.isOwner(anna.getUniqueId()));
        assertTrue(build(anna, 20, Material.DIRT).isEmpty());
    }

    @Test
    void menuLeadsToTheOtherWaystone() {
        Waystone start = build(anna, 10, Material.STONE).orElseThrow();
        Waystone target = build(anna, 100, Material.GRANITE).orElseThrow();
        rightClick(ben, start);
        assertTrue(WaystoneMenu.of(ben.getOpenInventory().getTopInventory()).isPresent());

        ben.simulateInventoryClick(0);
        server.getScheduler().performTicks(2);
        assertTrue(ben.getLocation().distance(target.pos().block().orElseThrow().getLocation()) < 4);
    }

    @Test
    void breakingIsReservedForTheOwner() {
        Waystone waystone = build(anna, 10, Material.STONE).orElseThrow();
        Block base = waystone.pos().block().orElseThrow();
        assertTrue(ben.simulateBlockBreak(base).isCancelled());
        assertTrue(api.registry().byId(waystone.id()).isPresent());
        assertFalse(anna.simulateBlockBreak(base).isCancelled());
        assertTrue(api.registry().byId(waystone.id()).isEmpty());
    }

    @Test
    void refusesToLandInsideWalls() {
        Waystone start = build(anna, 10, Material.STONE).orElseThrow();
        Waystone target = build(anna, 100, Material.STONE).orElseThrow();
        for (int x = 96; x <= 104; x++) {
            for (int z = -4; z <= 4; z++) {
                for (int y = GROUND + 1; y <= GROUND + 6; y++) {
                    if (x != 100 || z != 0) {
                        world.getBlockAt(x, y, z).setType(Material.STONE);
                    }
                }
            }
        }
        api.teleports().request(ben, start, target);
        assertTrue(ben.getLocation().getX() < 90);
    }

    @Test
    void travelCostsAreTakenOnlyWhenAffordable() throws Exception {
        setConfig("teleport.cost.xp-levels", 3);
        Waystone start = build(anna, 10, Material.STONE).orElseThrow();
        Waystone target = build(anna, 100, Material.STONE).orElseThrow();
        Location before = ben.getLocation();

        ben.setLevel(2);
        api.teleports().request(ben, start, target);
        assertEquals(before, ben.getLocation());
        assertEquals(2, ben.getLevel());

        ben.setLevel(5);
        api.teleports().request(ben, start, target);
        assertTrue(ben.getLocation().getX() > 90);
        assertEquals(2, ben.getLevel());
    }

    @Test
    void brokenConfigKeepsTheOldSettings() throws Exception {
        Files.writeString(plugin.getDataFolder().toPath().resolve("config.yml"), "menu:\n\trows: [");
        server.dispatchCommand(server.getConsoleSender(), "waystone reload");
        assertTrue(build(anna, 10, Material.STONE).isPresent());
    }

    @Test
    void foreignModulesCanAddRulesAndAreCleanedUp() {
        WaystoneModule closed = new WaystoneModule() {
            @Override
            public String id() {
                return "closed";
            }

            @Override
            public void enable(ModuleContext context) {
                TeleportRule rule = trip -> Optional.of("Heute geschlossen");
                context.extend(context.api().teleportRules(), 0, rule);
            }
        };
        Waystone start = build(anna, 10, Material.STONE).orElseThrow();
        Waystone target = build(anna, 100, Material.STONE).orElseThrow();
        int rules = api.teleportRules().all().size();

        api.registerModule(plugin, closed);
        api.teleports().request(ben, start, target);
        assertTrue(ben.getLocation().getX() < 90);

        api.unregisterModule(closed);
        assertEquals(rules, api.teleportRules().all().size());
        api.teleports().request(ben, start, target);
        assertTrue(ben.getLocation().getX() > 90);
    }

    @Test
    void aBrokenModuleDoesNotStopTheOthers() {
        api.registerModule(plugin, new WaystoneModule() {
            @Override
            public String id() {
                return "broken";
            }

            @Override
            public void enable(ModuleContext context) {
                throw new IllegalStateException("Absicht");
            }
        });
        server.dispatchCommand(server.getConsoleSender(), "waystone reload");
        assertTrue(build(anna, 10, Material.STONE).isPresent());
    }
}
