package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.functions.UI.AdminMenu;
import net.ndgwebdesign.parkCore.functions.UI.ParkMenuHolder;
import net.ndgwebdesign.parkCore.functions.UI.PlayerSelectMenu;
import net.ndgwebdesign.parkCore.functions.UI.RankPermissionSelectMenu;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public class AdminMenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ParkMenuHolder holder)) {
            return;
        }
        if (holder.getType() != ParkMenuHolder.MenuType.ADMIN) {
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        if (!player.hasPermission("parkcore.admin.gui")) {
            player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> player.closeInventory());
            return;
        }

        String action = holder.getSlotAction(event.getSlot());
        if (action == null) {
            return;
        }

        if (AdminMenu.ACTION_ASSIGN_RANK.equals(action)) {
            if (!player.hasPermission("parkcore.rank.gui")) {
                player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
                return;
            }
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> PlayerSelectMenu.open(player, 0));
        } else if (AdminMenu.ACTION_RANK_PERMISSIONS.equals(action)) {
            if (!player.hasPermission("parkcore.rank.permission")) {
                player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
                return;
            }
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> RankPermissionSelectMenu.open(player, 0));
        }
    }
}
