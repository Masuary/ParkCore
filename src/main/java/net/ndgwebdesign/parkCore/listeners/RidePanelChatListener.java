package net.ndgwebdesign.parkCore.listeners;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.managers.PendingPanelRequest;
import net.ndgwebdesign.parkCore.managers.RidePanelConfirmationManager;
import net.ndgwebdesign.parkCore.rides.RideOperateHook;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class RidePanelChatListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!RidePanelConfirmationManager.has(player)) {
            return;
        }

        event.setCancelled(true);
        String msg = ComponentUtil.plain(event.message()).trim();

        if (msg.equalsIgnoreCase("yes") || msg.equalsIgnoreCase("ja")) {
            PendingPanelRequest request = RidePanelConfirmationManager.remove(player);
            if (request == null) {
                return;
            }
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
                if (!player.isOnline()) {
                    return;
                }
                RideOperateHook hook = ParkCore.getInstance().getRideOperateHook();
                if (hook == null || !hook.isEnabled()) {
                    player.sendMessage(ComponentUtil.legacy("&cRideOperate is no longer available."));
                    return;
                }
                hook.createPanel(player, request.getAttractionName());
                player.sendMessage(ComponentUtil.legacy("&aRideOperate panel created for &e" + request.getAttractionName() + "&a."));
            });
            return;
        }

        if (msg.equalsIgnoreCase("no") || msg.equalsIgnoreCase("nee")) {
            RidePanelConfirmationManager.remove(player);
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
                if (player.isOnline()) {
                    player.sendMessage(ComponentUtil.legacy("&cRideOperate panel creation cancelled."));
                }
            });
            return;
        }

        Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
            if (player.isOnline()) {
                player.sendMessage(ComponentUtil.legacy("&ePlease type &ayes &eor &cno&e."));
            }
        });
    }
}
