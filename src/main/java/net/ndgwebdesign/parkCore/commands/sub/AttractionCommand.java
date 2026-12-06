package net.ndgwebdesign.parkCore.commands.sub;

import net.ndgwebdesign.parkCore.functions.attractions.CreateAttraction;
import net.ndgwebdesign.parkCore.functions.attractions.DeleteAttraction;
import net.ndgwebdesign.parkCore.functions.attractions.StatusAttraction;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.command.CommandSender;

import java.util.Locale;

public class AttractionCommand {

    private final CreateAttraction createAttraction = new CreateAttraction();
    private final DeleteAttraction deleteAttraction = new DeleteAttraction();
    private final StatusAttraction statusAttraction = new StatusAttraction();

    public boolean handle(CommandSender sender, String[] args) {
        if (!sender.hasPermission("parkcore.attraction")) {
            sender.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ComponentUtil.legacy("&e/parkcore att create <region> <name>"));
            sender.sendMessage(ComponentUtil.legacy("&e/parkcore att delete <name> &7(or: /parkcore att delete <region> <name>)"));
            sender.sendMessage(ComponentUtil.legacy("&e/parkcore att status <name> <open|closed|maintenance|testing>"));
            return true;
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "create" -> createAttraction.execute(sender, args);
            case "delete" -> deleteAttraction.execute(sender, args);
            case "status" -> statusAttraction.execute(sender, args);
            default -> {
                sender.sendMessage(ComponentUtil.legacy("&cUnknown attraction subcommand."));
                yield true;
            }
        };
    }
}
