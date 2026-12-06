package net.ndgwebdesign.parkCore.commands;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.audio.AudioRegionManager;
import net.ndgwebdesign.parkCore.commands.sub.AttractionCommand;
import net.ndgwebdesign.parkCore.commands.sub.AudioCommand;
import net.ndgwebdesign.parkCore.commands.sub.RankCommand;
import net.ndgwebdesign.parkCore.commands.sub.ReloadCommand;
import net.ndgwebdesign.parkCore.managers.AttractionManager;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.managers.WarpManager;
import net.ndgwebdesign.parkCore.rides.RideOperateHook;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.Locale;

public class ParkCoreCommand implements CommandExecutor {

    private final AudioCommand audioCommand;
    private final AttractionCommand attractionCommand = new AttractionCommand();
    private final RankCommand rankCommand = new RankCommand();

    public ParkCoreCommand(AudioCommand audioCommand) {
        this.audioCommand = audioCommand;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help") || args[0].equals("?")) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "att", "attraction" -> attractionCommand.handle(sender, args);
            case "rank" -> rankCommand.handle(sender, args);
            case "audio" -> audioCommand.handle(sender, args);
            case "reload" -> ReloadCommand.handle(sender);
            case "info" -> {
                sendInfo(sender);
                yield true;
            }
            default -> {
                sender.sendMessage(ComponentUtil.legacy("&cUnknown subcommand. Use &e/parkcore &cfor help."));
                yield true;
            }
        };
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ComponentUtil.legacy("&e&l=== ParkCore Help ==="));
        if (sender.hasPermission("parkcore.attraction")) {
            sender.sendMessage(ComponentUtil.legacy("&6/parkcore att create <region> <name> &7- Create an attraction and warp"));
            sender.sendMessage(ComponentUtil.legacy("&6/parkcore att delete <name> &7- Delete an attraction"));
            sender.sendMessage(ComponentUtil.legacy("&6/parkcore att status <name> <open|closed|maintenance|testing> &7- Set status"));
        }
        if (sender.hasPermission("parkcore.rank.create") || sender.hasPermission("parkcore.rank.set")
                || sender.hasPermission("parkcore.rank.gui") || sender.hasPermission("parkcore.rank.permission")) {
            sender.sendMessage(ComponentUtil.legacy("&6/parkcore rank <create|delete|set|info|gui|perm> &7- Manage ranks"));
        }
        if (sender.hasPermission("parkcore.audio.use")) {
            sender.sendMessage(ComponentUtil.legacy("&6/parkcore audio &7- Connect your browser audio client"));
        }
        if (sender.hasPermission("parkcore.audio.play")) {
            sender.sendMessage(ComponentUtil.legacy("&6/parkcore audio play <url> &7- Play .mp3/.ogg/.wav or YouTube link"));
        }
        if (sender.hasPermission("parkcore.audio.admin")) {
            sender.sendMessage(ComponentUtil.legacy("&6/parkcore audio playregion <name> <url> &7- Override audio in region"));
            sender.sendMessage(ComponentUtil.legacy("&6/parkcore audio region <pos1|pos2|create|worldedit|delete|list> &7- Manage regions"));
        }
        if (sender.hasPermission("parkcore.reload")) {
            sender.sendMessage(ComponentUtil.legacy("&6/parkcore reload &7- Reload ParkCore configuration"));
        }
        sender.sendMessage(ComponentUtil.legacy("&6/parkcore info &7- Plugin info and counts"));
    }

    private void sendInfo(CommandSender sender) {
        ParkCore plugin = ParkCore.getInstance();
        RideOperateHook hook = plugin.getRideOperateHook();
        sender.sendMessage(ComponentUtil.legacy("&e&l=== ParkCore Info ==="));
        sender.sendMessage(ComponentUtil.legacy("&6Version: &f" + plugin.getPluginMeta().getVersion()));
        sender.sendMessage(ComponentUtil.legacy("&6Authors: &f" + String.join(", ", plugin.getPluginMeta().getAuthors())));
        sender.sendMessage(ComponentUtil.legacy("&6Attractions: &f" + AttractionManager.getAttractionCount()));
        sender.sendMessage(ComponentUtil.legacy("&6Warps: &f" + WarpManager.getWarpCount()));
        sender.sendMessage(ComponentUtil.legacy("&6Ranks: &f" + RankManager.getAllRanks().size()));
        sender.sendMessage(ComponentUtil.legacy("&6Audio regions: &f" + AudioRegionManager.getAllRegions().size()));
        sender.sendMessage(ComponentUtil.legacy("&6RideOperate hook: &f"
                + (hook != null && hook.isEnabled() ? "Available" : "Not present")));
    }
}
