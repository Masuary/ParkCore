package net.ndgwebdesign.parkCore.commands.sub;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class AudioCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        return handle(sender, args);
    }

    public boolean handle(CommandSender sender, String[] args) {

        return true;
    }
}
