package io.github.dokriseum.waystone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.TeleportRule;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.config.Text;
import io.github.dokriseum.waystone.menu.ClickMenu;
import io.github.dokriseum.waystone.model.Scope;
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
import org.bukkit.block.sign.Side;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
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
        return build(player, world, x, base, "Ziel " + x, "global");
    }

    /** Baut Stein, Fackel und stehendes Schild. */
    private Optional<Waystone> build(
            PlayerMock player, World where, int x, Material base, String name, String scope) {
        Block stone = placeTorch(player, where, x, base);
        writeSign(player, stone.getRelative(BlockFace.SOUTH), name, scope);
        return api.registry().at(stone);
    }

    private Block placeTorch(PlayerMock player, World where, int x, Material base) {
        Block stone = where.getBlockAt(x, GROUND + 1, 0);
        stone.setType(base);
        player.simulateBlockPlace(Material.REDSTONE_TORCH, new Location(where, x, GROUND + 2, 0));
        server.getScheduler().performTicks(2);
        return stone;
    }

    private SignChangeEvent writeSign(PlayerMock player, Block sign, String... lines) {
        if (sign.getType() != Material.OAK_SIGN) {
            sign.setType(Material.OAK_SIGN);
        }
        String[] all = {"", "", "", ""};
        System.arraycopy(lines, 0, all, 0, lines.length);
        SignChangeEvent event = new SignChangeEvent(sign, player, all, Side.FRONT);
        server.getPluginManager().callEvent(event);
        server.getScheduler().performTicks(2);
        return event;
    }

    private Waystone current(Waystone waystone) {
        return api.registry().byId(waystone.id()).orElseThrow();
    }

    private static String iconName(PlayerMock player, int slot) {
        ItemStack item = player.getOpenInventory().getTopInventory().getItem(slot);
        return item == null || !item.hasItemMeta() ? "" : Text.plain(item.getItemMeta().getDisplayName());
    }

    private void rightClick(PlayerMock player, Waystone waystone) {
        rightClick(player, waystone.pos().block().orElseThrow());
    }

    private void rightClick(PlayerMock player, Block block) {
        server.getPluginManager().callEvent(new PlayerInteractEvent(
                player,
                Action.RIGHT_CLICK_BLOCK,
                player.getInventory().getItemInMainHand(),
                block,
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
        assertEquals("Ziel 10", waystone.name());
        assertTrue(waystone.isOwner(anna.getUniqueId()));
        assertTrue(build(anna, 20, Material.DIRT).isEmpty());
    }

    @Test
    void menuLeadsToTheOtherWaystone() {
        Waystone start = build(anna, 10, Material.STONE).orElseThrow();
        Waystone target = build(anna, 100, Material.GRANITE).orElseThrow();
        rightClick(ben, start);
        assertTrue(ClickMenu.of(ben.getOpenInventory().getTopInventory()).isPresent());

        // Platz 0 ist das Bild der Welt.
        assertEquals("Oberwelt", iconName(ben, 0));
        ben.simulateInventoryClick(1);
        server.getScheduler().performTicks(2);
        assertTrue(ben.getLocation().distance(target.pos().block().orElseThrow().getLocation()) < 4);
    }

    @Test
    void waystoneNeedsALabelledSign() {
        Waystone start = build(anna, 10, Material.STONE).orElseThrow();
        Block stone = placeTorch(anna, world, 100, Material.STONE);
        Waystone target = api.registry().at(stone).orElseThrow();
        assertFalse(api.access().canUse(anna, target));
        api.teleports().request(anna, start, target);
        assertTrue(anna.getLocation().getX() < 90);

        writeSign(anna, stone.getRelative(BlockFace.EAST), "Burg", "");
        assertFalse(current(target).hasSign());

        SignChangeEvent event = writeSign(anna, stone.getRelative(BlockFace.EAST), " Burg ", "LOKAL");
        assertEquals("Burg", current(target).name());
        assertEquals(Scope.LOCAL, current(target).scope());
        assertTrue(api.access().canUse(ben, current(target)));
        assertEquals("Lokal", Text.plain(event.getLine(1)));
    }

    @Test
    void strangersCannotLabelAWaystone() {
        Block stone = placeTorch(anna, world, 10, Material.STONE);
        writeSign(ben, stone.getRelative(BlockFace.EAST), "Bens Ding", "global");
        assertFalse(api.registry().at(stone).orElseThrow().hasSign());
    }

    @Test
    void localWaystonesStayInTheirWorldEvenForOperators() {
        TestWorld nether = new TestWorld(GROUND);
        nether.setName("world_nether");
        server.addWorld(nether);
        Waystone start = build(anna, 10, Material.STONE).orElseThrow();
        Waystone local = build(anna, nether, 20, Material.STONE, "Geheim", "lokal").orElseThrow();
        Waystone global = build(anna, nether, 40, Material.STONE, "Festung", "global").orElseThrow();
        Waystone near = build(anna, 60, Material.STONE).orElseThrow();

        ben.setOp(true);
        assertFalse(api.access().canUse(ben, local));
        assertTrue(api.access().canUse(ben, global));

        rightClick(ben, start);
        assertEquals("Oberwelt", iconName(ben, 0));
        assertEquals(near.name(), iconName(ben, 1));
        assertEquals("Nether", iconName(ben, 9));
        assertEquals("Festung", iconName(ben, 10));
        assertEquals("", iconName(ben, 11));

        ben.teleport(new Location(nether, 0.5, GROUND + 1, 3.5));
        assertTrue(api.access().canUse(ben, local));
    }

    @Test
    void editingTheSignNeedsItsOwnPermission() {
        Waystone waystone = build(anna, 10, Material.STONE).orElseThrow();
        Block sign = waystone.sign().block().orElseThrow();

        rightClick(anna, sign);
        assertTrue(ClickMenu.of(anna.getOpenInventory().getTopInventory()).isEmpty());
        assertTrue(writeSign(anna, sign, "Neu", "lokal").isCancelled());
        assertEquals("Ziel 10", current(waystone).name());

        anna.addAttachment(plugin, "waystone.sign.edit", true);
        rightClick(anna, sign);
        assertEquals("Name: Ziel 10", iconName(anna, 11));
        anna.simulateInventoryClick(13);
        assertEquals(Scope.LOCAL, current(waystone).scope());
        assertEquals("Lokal", iconName(anna, 13));
        assertFalse(writeSign(anna, sign, "Neu", "global").isCancelled());
        assertEquals("Neu", current(waystone).name());
        assertEquals(Scope.GLOBAL, current(waystone).scope());
    }

    @Test
    void foreignSignsNeedTheOthersPermission() {
        Waystone waystone = build(anna, 10, Material.STONE).orElseThrow();
        Block sign = waystone.sign().block().orElseThrow();
        ben.addAttachment(plugin, "waystone.sign.edit", true);
        assertTrue(writeSign(ben, sign, "Bens", "global").isCancelled());
        ben.addAttachment(plugin, "waystone.sign.edit.others", true);
        assertFalse(writeSign(ben, sign, "Bens", "global").isCancelled());
        assertEquals("Bens", current(waystone).name());
    }

    @Test
    void scopeCanBeForbidden() {
        ben.addAttachment(plugin, "waystone.scope.global", false);
        assertFalse(build(ben, 10, Material.STONE).orElseThrow().hasSign());
        assertTrue(build(ben, world, 30, Material.STONE, "Hütte", "lokal").orElseThrow().hasSign());
    }

    @Test
    void breakingTheSignSwitchesTheWaystoneOff() {
        Waystone waystone = build(anna, 10, Material.STONE).orElseThrow();
        Block sign = waystone.sign().block().orElseThrow();
        assertTrue(ben.simulateBlockBreak(sign).isCancelled());
        assertTrue(ben.simulateBlockBreak(sign.getRelative(BlockFace.DOWN)).isCancelled());

        anna.simulateBlockBreak(sign);
        server.getScheduler().performTicks(2);
        assertFalse(api.access().isReady(current(waystone)));
        writeSign(anna, sign, "Wieder da", "global");
        assertTrue(api.access().isReady(current(waystone)));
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
    void theSignCanBeOptional() throws Exception {
        Files.writeString(plugin.getDataFolder().toPath().resolve("config.yml"), "sign:\n  required: false\n");
        server.dispatchCommand(server.getConsoleSender(), "waystone reload");
        Block stone = placeTorch(anna, world, 10, Material.STONE);
        Waystone waystone = api.registry().at(stone).orElseThrow();
        assertTrue(api.access().canUse(ben, waystone));
        rightClick(ben, waystone);
        assertTrue(ClickMenu.of(ben.getOpenInventory().getTopInventory()).isPresent());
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
