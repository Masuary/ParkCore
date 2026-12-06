package net.ndgwebdesign.parkCore.commands;

import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.GameMode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public class GamemodeCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ComponentUtil.legacy("&cOnly players can use this command."));
            return true;
        }

        String commandName = cmd.getName().toLowerCase(Locale.ROOT);
        return switch (commandName) {
            case "gmc" -> setGamemode(player, GameMode.CREATIVE, "parkcore.gm.gmc", "Creative");
            case "gms" -> setGamemode(player, GameMode.SURVIVAL, "parkcore.gm.gms", "Survival");
            case "gma" -> setGamemode(player, GameMode.ADVENTURE, "parkcore.gm.gma", "Adventure");
            case "gmsp" -> setGamemode(player, GameMode.SPECTATOR, "parkcore.gm.gmsp", "Spectator");
            default -> {
                player.sendMessage(ComponentUtil.legacy("&cUnknown gamemode command."));
                yield true;
            }
        };
    }

    private boolean setGamemode(Player player, GameMode mode, String permission, String displayName) {
        if (!player.hasPermission(permission)) {
            player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }
        player.setGameMode(mode);
        player.sendMessage(ComponentUtil.legacy("&aGamemode set to &e" + displayName + "&a."));
        return true;
    }
}
