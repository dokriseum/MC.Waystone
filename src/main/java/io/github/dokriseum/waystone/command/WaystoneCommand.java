package io.github.dokriseum.waystone.command;

import io.github.dokriseum.waystone.api.ExtensionPoint;
import io.github.dokriseum.waystone.api.SubCommand;
import io.github.dokriseum.waystone.config.Messages;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

/** Verteilt /waystone auf die eingehängten Unterbefehle und zeigt die Hilfe. */
public final class WaystoneCommand implements TabExecutor {

    private static final String HELP = "help";

    private final Messages messages;
    private final ExtensionPoint<SubCommand> subCommands;

    public WaystoneCommand(Messages messages, ExtensionPoint<SubCommand> subCommands) {
        this.messages = messages;
        this.subCommands = subCommands;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase(HELP)) {
            help(sender);
            return true;
        }
        Optional<SubCommand> subCommand = find(args[0]);
        if (subCommand.isEmpty()) {
            messages.send(sender, "command-unknown");
        } else if (!isAllowed(sender, subCommand.get())) {
            messages.send(sender, "no-permission");
        } else {
            subCommand.get().run(sender, rest(args));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length > 1) {
            return find(args[0])
                    .filter(subCommand -> isAllowed(sender, subCommand))
                    .map(subCommand -> subCommand.complete(sender, rest(args)))
                    .orElse(List.of());
        }
        String typed = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        return Stream.concat(
                        Stream.of(HELP),
                        subCommands.all().stream()
                                .filter(subCommand -> isAllowed(sender, subCommand))
                                .map(SubCommand::name))
                .filter(name -> name.startsWith(typed))
                .toList();
    }

    private void help(CommandSender sender) {
        messages.send(sender, "command-help-header");
        helpLine(sender, HELP, HELP);
        subCommands.all().stream()
                .filter(subCommand -> isAllowed(sender, subCommand))
                .forEach(subCommand -> helpLine(sender, subCommand.name(), subCommand.usage()));
    }

    private void helpLine(CommandSender sender, String name, String usage) {
        messages.send(
                sender, "command-help-line", "usage", usage, "description", messages.text("help-" + name));
    }

    private Optional<SubCommand> find(String name) {
        return subCommands.all().stream()
                .filter(subCommand -> subCommand.name().equalsIgnoreCase(name))
                .findFirst();
    }

    private static boolean isAllowed(CommandSender sender, SubCommand subCommand) {
        return subCommand.permission() == null || sender.hasPermission(subCommand.permission());
    }

    private static List<String> rest(String[] args) {
        return Arrays.asList(args).subList(1, args.length);
    }
}
