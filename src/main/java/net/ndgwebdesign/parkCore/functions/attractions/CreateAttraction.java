package net.ndgwebdesign.parkCore.functions.attractions;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.managers.AttractionConfigManager;
import net.ndgwebdesign.parkCore.managers.AttractionManager;
import net.ndgwebdesign.parkCore.managers.PendingPanelRequest;
import net.ndgwebdesign.parkCore.managers.RidePanelConfirmationManager;
import net.ndgwebdesign.parkCore.managers.WarpManager;
import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.objects.AttractionStatus;
import net.ndgwebdesign.parkCore.rides.RideOperateHook;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class CreateAttraction {

    public boolean execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ComponentUtil.legacy("&cThis command can only be used by players."));
            return true;
        }

        if (args.length < 4) {
            player.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore att create <region> <name>"));
            return true;
        }

        String region = args[2];
        String name = args[3];

        if (!ComponentUtil.isValidKey(region) || !ComponentUtil.isValidKey(name)) {
            player.sendMessage(ComponentUtil.legacy("&cRegion and attraction names may only contain letters, numbers, '-' and '_'."));
            return true;
        }

        if (AttractionManager.exists(name)) {
            player.sendMessage(ComponentUtil.legacy("&cAttraction &e" + name + " &calready exists."));
            return true;
        }

        Attraction attraction = new Attraction(name, region);
        attraction.setStatusWithoutSignUpdate(AttractionStatus.CLOSED);
        attraction.setLocation(player.getLocation());

        AttractionManager.addAttraction(attraction);
        AttractionConfigManager.addAttraction(region, name, AttractionStatus.CLOSED, player.getLocation());

        if (!WarpManager.exists(name)) {
            WarpManager.createWarp(name, player.getLocation());
        }

        player.sendMessage(ComponentUtil.legacy("&aAttraction &e" + name + " &ahas been created in region &f" + region + "&a."));

        RideOperateHook hook = ParkCore.getInstance().getRideOperateHook();
        if (hook != null && hook.isEnabled()) {
            player.sendMessage(ComponentUtil.legacy("&eDo you want to create a RideOperate panel for &f" + name + "&e?"));
            player.sendMessage(ComponentUtil.legacy("&7Type &ayes &7or &cno &7in chat (30 seconds)."));

            PendingPanelRequest request = new PendingPanelRequest(name);
            RidePanelConfirmationManager.add(player, request);

            Bukkit.getScheduler().runTaskLater(ParkCore.getInstance(), () -> {
                if (RidePanelConfirmationManager.removeIfMatch(player.getUniqueId(), request) && player.isOnline()) {
                    player.sendMessage(ComponentUtil.legacy("&7RideOperate panel confirmation expired."));
                }
            }, 20L * 30);
        }

        return true;
    }
}
