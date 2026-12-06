package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.functions.UI.AttractionMenu;
import net.ndgwebdesign.parkCore.functions.UI.ParkMenuHolder;
import net.ndgwebdesign.parkCore.managers.WarpManager;
import net.ndgwebdesign.parkCore.objects.Warp;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public class AttractionMenuClickListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ParkMenuHolder holder)) {
            return;
        }
        if (holder.getType() != ParkMenuHolder.MenuType.ATTRACTIONS) {
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        String action = holder.getSlotAction(event.getSlot());
        if (action == null) {
            return;
        }

        switch (action) {
            case AttractionMenu.ACTION_REGION -> {
                String region = holder.getSlotValue(event.getSlot());
                if (region != null) {
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> AttractionMenu.open(player, region, 0));
                }
            }
            case AttractionMenu.ACTION_PREV ->
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(),
                            () -> AttractionMenu.open(player, holder.getRegionName(), holder.getPage() - 1));
            case AttractionMenu.ACTION_NEXT ->
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(),
                            () -> AttractionMenu.open(player, holder.getRegionName(), holder.getPage() + 1));
            case AttractionMenu.ACTION_ATTRACTION -> {
                if (!player.hasPermission("parkcore.warp.use")) {
                    player.sendMessage(ComponentUtil.legacy("&cYou don't have permission to use warps."));
                    return;
                }
                String attractionName = holder.getSlotValue(event.getSlot());
                if (attractionName == null) {
                    return;
                }
                Warp warp = WarpManager.getWarp(attractionName);
                if (warp == null) {
                    player.sendMessage(ComponentUtil.legacy("&cNo warp found for attraction &e" + attractionName));
                    return;
                }
                Location target = warp.getLocation();
                if (target == null || target.getWorld() == null) {
                    player.sendMessage(ComponentUtil.legacy("&cThe destination world for &e" + attractionName + " &cis not loaded."));
                    return;
                }
                Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
                    if (player.isOnline()) {
                        player.closeInventory();
                        player.teleport(target);
                        player.sendMessage(ComponentUtil.legacy("&aTeleported to &e" + attractionName + "&a."));
                    }
                });
            }
            default -> {
            }
        }
    }
}
