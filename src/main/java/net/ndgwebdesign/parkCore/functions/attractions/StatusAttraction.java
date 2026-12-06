package net.ndgwebdesign.parkCore.functions.attractions;

import net.ndgwebdesign.parkCore.functions.UI.AttractionMenu;
import net.ndgwebdesign.parkCore.managers.AttractionConfigManager;
import net.ndgwebdesign.parkCore.managers.AttractionManager;
import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.objects.AttractionStatus;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

import java.util.Locale;

public class StatusAttraction {

    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore att status <attraction> <open|closed|maintenance|testing>"));
            return true;
        }

        String lookupName = args[2];
        String statusArg = args[3].toUpperCase(Locale.ROOT);

        Attraction attraction = AttractionManager.getAttraction(lookupName);
        if (attraction == null) {
            sender.sendMessage(ComponentUtil.legacy("&cAttraction &e" + lookupName + " &cdoes not exist."));
            return true;
        }

        AttractionStatus status;
        try {
            status = AttractionStatus.valueOf(statusArg);
        } catch (IllegalArgumentException ex) {
            sender.sendMessage(ComponentUtil.legacy("&cInvalid status. Use: open, closed, maintenance, or testing."));
            return true;
        }

        attraction.setStatus(status);
        AttractionConfigManager.addAttraction(
                attraction.getRegion(),
                attraction.getName(),
                status,
                attraction.getLocation()
        );

        String formatted = AttractionMenu.formatStatus(status);
        sender.sendMessage(ComponentUtil.legacy("&aStatus of attraction &e" + attraction.getName()
                + " &ais now &f" + formatted + "&a."));

        Bukkit.broadcast(ComponentUtil.legacy("&e[Attraction Update] &f" + attraction.getName()
                + " &ais now &f" + formatted + "&a."));
        return true;
    }
}
