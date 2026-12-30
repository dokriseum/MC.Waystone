package io.github.dokriseum.waystone.command;

import io.github.dokriseum.waystone.api.SubCommand;
import io.github.dokriseum.waystone.api.WaystoneApi;
import io.github.dokriseum.waystone.core.NamePolicy;
import io.github.dokriseum.waystone.core.Permissions;
import io.github.dokriseum.waystone.core.WaystonePlaceholders;
import io.github.dokriseum.waystone.model.Waystone;
import java.util.Comparator;
import java.util.List;
import org.bukkit.command.CommandSender;

/** /waystone list */
public final class ListCommand implements SubCommand {

    private static final int PAGE_SIZE = 10;

    private final WaystoneApi api;

    public ListCommand(WaystoneApi api) {
        this.api = api;
    }

    @Override
    public String name() {
        return "list";
    }

    @Override
    public String usage() {
        return "list [Seite]";
    }

    @Override
    public String permission() {
        return Permissions.COMMAND_LIST;
    }

    @Override
    public void run(CommandSender sender, List<String> args) {
        List<Waystone> waystones = api.access().usableBy(sender).stream()
                .sorted(Comparator.comparing(waystone -> NamePolicy.key(waystone.name())))
                .toList();
        if (waystones.isEmpty()) {
            api.messages().send(sender, "command-list-empty");
            return;
        }
        int pages = Math.ceilDiv(waystones.size(), PAGE_SIZE);
        int page = Math.clamp(args.isEmpty() ? 1 : parse(args.getFirst()), 1, pages);
        api.messages().send(
                sender, "command-list-header", "count", waystones.size(), "page", page, "pages", pages);
        waystones.stream()
                .skip((page - 1L) * PAGE_SIZE)
                .limit(PAGE_SIZE)
                .forEach(waystone -> api.messages().send(
                        sender, "command-list-line", WaystonePlaceholders.of(waystone, api)));
    }

    private static int parse(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
