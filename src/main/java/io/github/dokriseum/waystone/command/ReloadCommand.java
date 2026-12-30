package io.github.dokriseum.waystone.command;

import io.github.dokriseum.waystone.api.SubCommand;
import io.github.dokriseum.waystone.config.Messages;
import io.github.dokriseum.waystone.core.Permissions;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.bukkit.command.CommandSender;

/** /waystone reload */
public final class ReloadCommand implements SubCommand {

    private final Messages messages;
    private final BooleanSupplier reload;

    /** @param reload lädt die Einstellungen neu und meldet, ob das geklappt hat */
    public ReloadCommand(Messages messages, BooleanSupplier reload) {
        this.messages = messages;
        this.reload = reload;
    }

    @Override
    public String name() {
        return "reload";
    }

    @Override
    public String permission() {
        return Permissions.RELOAD;
    }

    @Override
    public void run(CommandSender sender, List<String> args) {
        messages.send(sender, reload.getAsBoolean() ? "command-reloaded" : "command-reload-failed");
    }
}
