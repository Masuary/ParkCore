package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.functions.UI.ParkMenuHolder;
import net.ndgwebdesign.parkCore.functions.UI.RankPermissionMenu;
import net.ndgwebdesign.parkCore.functions.UI.RankPermissionSelectMenu;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.objects.Rank;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public class RankPermissionSelectListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ParkMenuHolder holder)) {
            return;
        }
        if (holder.getType() != ParkMenuHolder.MenuType.RANK_PERMISSION_SELECT) {
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        if (!player.hasPermission("parkcore.rank.permission")) {
            player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> player.closeInventory());
            return;
        }

        String action = holder.getSlotAction(event.getSlot());
        if (action == null) {
            return;
        }

        if (RankPermissionSelectMenu.ACTION_PREV.equals(action)) {
            Bukkit.getScheduler().runTask(ParkCore.getInstance(),
                    () -> RankPermissionSelectMenu.open(player, holder.getPage() - 1));
            return;
        }
        if (RankPermissionSelectMenu.ACTION_NEXT.equals(action)) {
            Bukkit.getScheduler().runTask(ParkCore.getInstance(),
                    () -> RankPermissionSelectMenu.open(player, holder.getPage() + 1));
            return;
        }
        if (!RankPermissionSelectMenu.ACTION_SELECT_RANK.equals(action)) {
            return;
        }

        String rankName = holder.getSlotValue(event.getSlot());
        Rank rank = RankManager.getRank(rankName);
        if (rank == null) {
            player.sendMessage(ComponentUtil.legacy("&cRank no longer exists."));
            return;
        }

        Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> RankPermissionMenu.open(player, rank, 0));
    }
}
