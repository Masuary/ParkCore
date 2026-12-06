package net.ndgwebdesign.parkCore.functions.attractions;

import net.ndgwebdesign.parkCore.managers.AttractionConfigManager;
import net.ndgwebdesign.parkCore.managers.AttractionManager;
import net.ndgwebdesign.parkCore.managers.WarpManager;
import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.command.CommandSender;

public class DeleteAttraction {

    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore att delete <name> &7(or: /parkcore att delete <region> <name>)"));
            return true;
        }

        String region;
        String lookupName;

        if (args.length >= 4) {
            region = args[2];
            lookupName = args[3];

            if (!AttractionConfigManager.regionExists(region)) {
                sender.sendMessage(ComponentUtil.legacy("&cRegion &e" + region + " &cdoes not exist."));
                return true;
            }

            if (!AttractionManager.exists(lookupName)) {
                sender.sendMessage(ComponentUtil.legacy("&cAttraction &e" + lookupName + " &cdoes not exist."));
                return true;
            }

            Attraction attraction = AttractionManager.getAttraction(lookupName);
            if (!attraction.getRegion().equalsIgnoreCase(region)) {
                sender.sendMessage(ComponentUtil.legacy("&cAttraction &e" + attraction.getName() + " &cis not in region &e" + region + "&c."));
                sender.sendMessage(ComponentUtil.legacy("&7Located in region: &f" + attraction.getRegion()));
                return true;
            }
            region = attraction.getRegion();
            lookupName = attraction.getName();
        } else {
            lookupName = args[2];

            if (!AttractionManager.exists(lookupName)) {
                sender.sendMessage(ComponentUtil.legacy("&cAttraction &e" + lookupName + " &cdoes not exist."));
                return true;
            }

            Attraction attraction = AttractionManager.getAttraction(lookupName);
            region = attraction.getRegion();
            lookupName = attraction.getName();
        }

        AttractionManager.removeAttraction(lookupName);

        if (WarpManager.exists(lookupName)) {
            WarpManager.removeWarp(lookupName);
        }

        boolean removed = AttractionConfigManager.removeAttraction(region, lookupName);
        if (!removed) {
            sender.sendMessage(ComponentUtil.legacy("&cError deleting attraction from config."));
            return true;
        }

        sender.sendMessage(ComponentUtil.legacy("&aAttraction &e" + lookupName + " &ahas been removed."));
        sender.sendMessage(ComponentUtil.legacy("&7Region: &f" + region));
        return true;
    }
}
