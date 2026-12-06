package net.ndgwebdesign.parkCore.commands.sub;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.command.CommandSender;

import java.util.logging.Level;

public final class ReloadCommand {

    private ReloadCommand() {
    }

    public static boolean handle(CommandSender sender) {
        if (!sender.hasPermission("parkcore.reload")) {
            sender.sendMessage(ComponentUtil.legacy("&cYou don't have permission to reload ParkCore."));
            return true;
        }

        sender.sendMessage(ComponentUtil.legacy("&eReloading ParkCore..."));

        try {
            ParkCore.getInstance().reloadAll();
            sender.sendMessage(ComponentUtil.legacy("&aParkCore successfully reloaded."));
        } catch (Exception e) {
            sender.sendMessage(ComponentUtil.legacy("&cAn error occurred while reloading ParkCore. Check console."));
            ParkCore.getInstance().getLogger().log(Level.SEVERE, "Error while reloading ParkCore", e);
        }

        return true;
    }
}
