package net.ndgwebdesign.parkCore.commands;

import net.ndgwebdesign.parkCore.managers.WarpManager;
import net.ndgwebdesign.parkCore.objects.Warp;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;

public class WarpCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ComponentUtil.legacy("&cOnly players can use warps."));
            return true;
        }

        if (args.length == 0) {
            Collection<Warp> all = WarpManager.getAllWarps();
            if (all.isEmpty()) {
                player.sendMessage(ComponentUtil.legacy("&eNo warps available. Usage: /warp <name>"));
            } else {
                String names = String.join(", ", all.stream().map(Warp::getName).toList());
                player.sendMessage(ComponentUtil.legacy("&eAvailable warps: &f" + names));
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("create")) {
            if (!player.hasPermission("parkcore.warp.create")) {
                player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
                return true;
            }
            if (args.length < 2) {
                player.sendMessage(ComponentUtil.legacy("&eUsage: /warp create <name>"));
                return true;
            }
            String name = args[1];
            if (!ComponentUtil.isValidKey(name)) {
                player.sendMessage(ComponentUtil.legacy("&cInvalid warp name. Use letters, numbers, '-' or '_' only."));
                return true;
            }
            if (WarpManager.exists(name)) {
                player.sendMessage(ComponentUtil.legacy("&cWarp &e" + name + " &calready exists."));
                return true;
            }
            WarpManager.createWarp(name, player.getLocation());
            player.sendMessage(ComponentUtil.legacy("&aWarp &e" + name + " &acreated."));
            return true;
        }

        if (args[0].equalsIgnoreCase("delete")) {
            if (!player.hasPermission("parkcore.warp.delete")) {
                player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
                return true;
            }
            if (args.length < 2) {
                player.sendMessage(ComponentUtil.legacy("&eUsage: /warp delete <name>"));
                return true;
            }
            String name = args[1];
            if (!WarpManager.deleteWarp(name)) {
                player.sendMessage(ComponentUtil.legacy("&cWarp &e" + name + " &cdoes not exist."));
                return true;
            }
            player.sendMessage(ComponentUtil.legacy("&aWarp &e" + name + " &adeleted."));
            return true;
        }

        if (!player.hasPermission("parkcore.warp.use")) {
            player.sendMessage(ComponentUtil.legacy("&cYou don't have permission to use warps."));
            return true;
        }

        String name = args[0];
        Warp warp = WarpManager.getWarp(name);
        if (warp == null) {
            player.sendMessage(ComponentUtil.legacy("&cWarp &e" + name + " &cdoes not exist."));
            return true;
        }

        Location target = warp.getLocation();
        if (target == null || target.getWorld() == null) {
            player.sendMessage(ComponentUtil.legacy("&cThe destination world for warp &e" + warp.getName() + " &cis not loaded."));
            return true;
        }

        player.teleport(target);
        player.sendMessage(ComponentUtil.legacy("&aTeleported to &e" + warp.getName() + "&a."));
        return true;
    }
}
