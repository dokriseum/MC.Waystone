package io.github.dokriseum.waystone.module;

import io.github.dokriseum.waystone.api.MenuButton;
import io.github.dokriseum.waystone.api.ModuleContext;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.api.WaystoneModule;
import io.github.dokriseum.waystone.api.event.WaystoneChangedEvent;
import io.github.dokriseum.waystone.api.event.WaystoneCreatedEvent;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.core.WaystonePlaceholders;
import io.github.dokriseum.waystone.menu.Icons;
import io.github.dokriseum.waystone.menu.SettingsMenu;
import io.github.dokriseum.waystone.model.BlockPos;
import io.github.dokriseum.waystone.model.Scope;
import io.github.dokriseum.waystone.model.Waystone;
import io.github.dokriseum.waystone.sign.SignPlaces;
import io.github.dokriseum.waystone.sign.SignSettings;
import io.github.dokriseum.waystone.sign.SignText;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Das Schild am Stein: legt Namen und Reichweite fest und öffnet später die Einstellungen. */
public final class SignModule implements WaystoneModule {

    @Override
    public String id() {
        return "sign";
    }

    @Override
    public void enable(ModuleContext context) {
        if (!context.config().bool("enabled")) {
            return;
        }
        WaystoneApi api = context.api();
        SignSettings settings = SignSettings.read(context.config());
        Signs signs = new Signs(context, settings);
        context.listen(signs);
        context.extend(api.settingButtons(), 100, new NameButton(signs, settings));
        context.extend(api.settingButtons(), 200, new ScopeButton(api, settings));
        if (settings.required()) {
            context.extend(api.readiness(), 100, Waystone::hasSign);
            context.extend(api.interactionHandlers(), InteractionOrder.SIGN, (player, waystone, item) -> {
                if (waystone.hasSign()) {
                    return false;
                }
                api.messages().send(player, "sign-needed");
                return true;
            });
        }
    }

    private static boolean maySetScope(Player player, Scope scope) {
        return player.hasPermission(Permissions.ADMIN) || player.hasPermission(Permissions.of(scope));
    }

    private static final class Signs implements Listener {

        /** Entweder die geprüfte neue Fassung oder eine fertige Fehlermeldung. */
        private record Reading(Waystone waystone, String problem) {}

        private final ModuleContext context;
        private final WaystoneApi api;
        private final Messages messages;
        private final SignSettings settings;
        private final SignText text;

        private Signs(ModuleContext context, SignSettings settings) {
            this.context = context;
            this.api = context.api();
            this.messages = api.messages();
            this.settings = settings;
            this.text = new SignText(api, settings);
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onWrite(SignChangeEvent event) {
            Optional<Waystone> linked = api.registry().bySign(event.getBlock());
            if (linked.isPresent()) {
                edit(event, linked.get());
            } else if (event.getSide() == Side.FRONT) {
                SignPlaces.waystoneFor(event.getBlock(), api.registry())
                        .filter(waystone -> mayLabel(event.getPlayer(), waystone))
                        .ifPresent(waystone -> label(event, waystone));
            }
        }

        /** War das Schild schon vor der Fackel da, wird es gleich mitgelesen. */
        @EventHandler(priority = EventPriority.LOW)
        public void onCreated(WaystoneCreatedEvent event) {
            Waystone waystone = event.getWaystone();
            Stream<Block> signs = waystone.pos().block().stream().flatMap(SignPlaces::signsAt);
            boolean labelled = signs
                    .filter(sign -> api.registry().bySign(sign).isEmpty())
                    .anyMatch(sign -> labelFromExisting(event.getPlayer(), waystone, sign));
            if (!labelled && settings.required()) {
                messages.send(event.getPlayer(), "sign-needed");
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onChanged(WaystoneChangedEvent event) {
            if (event.getWaystone().hasSign()) {
                renderSoon(event.getWaystone().id());
            }
        }

        @EventHandler(priority = EventPriority.HIGH)
        public void onClick(PlayerInteractEvent event) {
            if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.useInteractedBlock() == Event.Result.DENY) {
                return;
            }
            Optional<Waystone> clicked = api.registry().bySign(event.getClickedBlock());
            if (clicked.isEmpty()) {
                return;
            }
            // Immer sperren, auch beim Schleichen: Sonst öffnet Minecraft seinen eigenen Editor.
            event.setCancelled(true);
            Player player = event.getPlayer();
            if (event.getHand() != EquipmentSlot.HAND || !api.waystones().verify(clicked.get())) {
                return;
            }
            if (api.access().may(player, Permissions.SIGN_EDIT, clicked.get())) {
                new SettingsMenu(context.plugin(), api, player, clicked.get()).open();
            } else {
                messages.send(
                        player,
                        api.access().refusalKey(player, Permissions.SIGN_EDIT),
                        "owner",
                        clicked.get().ownerName());
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onBreak(BlockBreakEvent event) {
            if (settings.required()
                    && api.registry().at(event.getBlock()).isEmpty()
                    && api.registry().dependingOn(event.getBlock()).isPresent()) {
                messages.send(event.getPlayer(), "sign-gone");
            }
        }

        /** Öffnet den Schild-Editor von Minecraft. Das Ergebnis kommt als SignChangeEvent zurück. */
        void openEditor(Player player, Waystone waystone) {
            context.plugin().getServer().getScheduler().runTask(context.plugin(), () -> {
                player.closeInventory();
                render(waystone.id()).ifPresent(sign -> {
                    // In mit Wachs versiegelte Schilder kann man nichts schreiben.
                    sign.setWaxed(false);
                    sign.update();
                    player.openSign(sign, Side.FRONT);
                });
            });
        }

        private void label(SignChangeEvent event, Waystone waystone) {
            Reading reading = read(event.getPlayer(), waystone, event.getLines());
            if (reading.problem() != null) {
                sendProblem(event.getPlayer(), reading);
                return;
            }
            link(event.getPlayer(), reading.waystone(), event.getBlock());
            show(event, waystone.id());
        }

        private void edit(SignChangeEvent event, Waystone waystone) {
            Player player = event.getPlayer();
            if (event.getSide() != Side.FRONT || !api.access().may(player, Permissions.SIGN_EDIT, waystone)) {
                event.setCancelled(true);
                return;
            }
            Reading reading = read(player, waystone, event.getLines());
            if (reading.problem() != null) {
                event.setCancelled(true);
                sendProblem(player, reading);
                // Der Client zeigt sonst weiter das, was gerade abgelehnt wurde.
                renderSoon(waystone.id());
                return;
            }
            Waystone wanted = reading.waystone();
            api.waystones().update(
                    waystone.id(), current -> current.withName(wanted.name()).withScope(wanted.scope()));
            show(event, waystone.id());
            messages.send(player, "sign-saved", "name", wanted.name(), "scope", scope(wanted));
        }

        private boolean labelFromExisting(Player player, Waystone waystone, Block block) {
            if (!(block.getState() instanceof Sign sign)) {
                return false;
            }
            Reading reading = read(player, waystone, sign.getSide(Side.FRONT).getLines());
            if (reading.problem() != null) {
                return false;
            }
            link(player, reading.waystone(), block);
            return true;
        }

        private Reading read(Player player, Waystone waystone, String[] lines) {
            NamePolicy.Result name = waystone.hasSign() && text.showsName(lines[0], waystone)
                    ? new NamePolicy.Result(waystone.name(), null)
                    : api.names().check(player, lines[0], waystone);
            if (!name.isValid()) {
                return new Reading(null, name.problem());
            }
            Optional<Scope> scope = text.readScope(lines[1]);
            if (scope.isEmpty()) {
                return new Reading(null, messages.text("sign-scope-missing"));
            }
            boolean scopeChanges = !waystone.hasSign() || scope.get() != waystone.scope();
            if (scopeChanges && !maySetScope(player, scope.get())) {
                return new Reading(null, messages.text(
                        "sign-scope-forbidden", "scope", WaystonePlaceholders.scope(scope.get(), messages)));
            }
            return new Reading(waystone.withName(name.name()).withScope(scope.get()), null);
        }

        private void link(Player player, Waystone wanted, Block sign) {
            api.waystones().update(wanted.id(), current -> current
                    .withName(wanted.name())
                    .withScope(wanted.scope())
                    .withSign(BlockPos.of(sign)));
            messages.send(player, "sign-linked", "name", wanted.name(), "scope", scope(wanted));
        }

        /** Die erste Beschriftung gehört zum Bauen. Erst das Ändern braucht ein eigenes Recht. */
        private boolean mayLabel(Player player, Waystone waystone) {
            return api.access().may(player, Permissions.CREATE, waystone)
                    || api.access().may(player, Permissions.SIGN_EDIT, waystone);
        }

        private void sendProblem(Player player, Reading reading) {
            if (!reading.problem().isEmpty()) {
                player.sendMessage(reading.problem());
            }
        }

        private String scope(Waystone waystone) {
            return WaystonePlaceholders.scope(waystone.scope(), messages);
        }

        private void show(SignChangeEvent event, UUID id) {
            api.registry().byId(id).ifPresent(waystone -> {
                String[] lines = text.render(waystone);
                for (int line = 0; line < lines.length; line++) {
                    event.setLine(line, lines[line]);
                }
            });
        }

        private void renderSoon(UUID id) {
            context.plugin().getServer().getScheduler().runTask(context.plugin(), () -> render(id));
        }

        /** Schreibt den aktuellen Stand auf das Schild, sofern es gerade geladen ist. */
        private Optional<Sign> render(UUID id) {
            Optional<Waystone> waystone = api.registry().byId(id)
                    .filter(Waystone::hasSign)
                    .filter(candidate -> candidate.sign().isLoaded());
            if (waystone.isEmpty()
                    || !(waystone.get().sign().block().orElseThrow().getState() instanceof Sign sign)) {
                return Optional.empty();
            }
            String[] lines = text.render(waystone.get());
            for (int line = 0; line < lines.length; line++) {
                sign.getSide(Side.FRONT).setLine(line, lines[line]);
            }
            sign.update();
            return Optional.of(sign);
        }
    }

    private record NameButton(Signs signs, SignSettings settings) implements MenuButton {

        @Override
        public int column() {
            return 2;
        }

        @Override
        public Optional<ItemStack> icon(Player player, Waystone waystone) {
            if (!waystone.hasSign()) {
                return Optional.empty();
            }
            Messages messages = signs.messages;
            return Optional.of(Icons.create(
                    settings.nameIcon(),
                    messages.text("settings-name", "name", waystone.name()),
                    List.of(messages.text("settings-name-hint"))));
        }

        @Override
        public void click(Player player, Waystone waystone) {
            signs.openEditor(player, waystone);
        }
    }

    private record ScopeButton(WaystoneApi api, SignSettings settings) implements MenuButton {

        @Override
        public int column() {
            return 4;
        }

        @Override
        public Optional<ItemStack> icon(Player player, Waystone waystone) {
            boolean global = waystone.scope() == Scope.GLOBAL;
            String key = global ? "settings-global" : "settings-local";
            return Optional.of(Icons.create(
                    global ? settings.globalIcon() : settings.localIcon(),
                    api.messages().text(key),
                    List.of(api.messages().text(key + "-hint"))));
        }

        @Override
        public void click(Player player, Waystone waystone) {
            Scope wanted = waystone.scope().toggled();
            String scope = WaystonePlaceholders.scope(wanted, api.messages());
            if (maySetScope(player, wanted)) {
                api.waystones().update(waystone.id(), current -> current.withScope(wanted));
                api.messages().send(player, "sign-saved", "name", waystone.name(), "scope", scope);
            } else {
                api.messages().send(player, "sign-scope-forbidden", "scope", scope);
            }
        }
    }
}
