package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.functions.UI.ParkMenuHolder;
import net.ndgwebdesign.parkCore.functions.UI.RankMenu;
import net.ndgwebdesign.parkCore.functions.UI.RankPermissionMenu;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.objects.Rank;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public class RankMenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player staff)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ParkMenuHolder holder)) {
            return;
        }
        if (holder.getType() != ParkMenuHolder.MenuType.RANK_ASSIGN) {
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        if (!staff.hasPermission("parkcore.rank.gui")) {
            staff.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> staff.closeInventory());
            return;
        }

        String action = holder.getSlotAction(event.getSlot());
        if (action == null) {
            return;
        }

        Player target = holder.getTargetPlayerUuid() != null ? Bukkit.getPlayer(holder.getTargetPlayerUuid()) : null;

        if (RankMenu.ACTION_PREV.equals(action)) {
            if (target != null && target.isOnline()) {
                Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> RankMenu.open(staff, target, holder.getPage() - 1));
            }
            return;
        }
        if (RankMenu.ACTION_NEXT.equals(action)) {
            if (target != null && target.isOnline()) {
                Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> RankMenu.open(staff, target, holder.getPage() + 1));
            }
            return;
        }
        if (!RankMenu.ACTION_RANK.equals(action)) {
            return;
        }

        String rankName = holder.getSlotValue(event.getSlot());
        Rank rank = RankManager.getRank(rankName);
        if (rank == null) {
            staff.sendMessage(ComponentUtil.legacy("&cRank no longer exists."));
            return;
        }

        if (event.isRightClick()) {
            if (!staff.hasPermission("parkcore.rank.permission")) {
                staff.sendMessage(ComponentUtil.legacy("&cYou don't have permission to edit rank permissions."));
                return;
            }
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> RankPermissionMenu.open(staff, rank, 0));
            return;
        }

        if (!staff.hasPermission("parkcore.rank.set")) {
            staff.sendMessage(ComponentUtil.legacy("&cYou don't have permission to assign ranks."));
            return;
        }

        if (target == null || !target.isOnline()) {
            staff.sendMessage(ComponentUtil.legacy("&cTarget player is no longer online."));
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> staff.closeInventory());
            return;
        }

        RankManager.setPlayerRank(target, rank.getName());
        staff.sendMessage(ComponentUtil.legacy("&aRank of &e" + target.getName() + " &achanged to &f" + rank.getDisplayName()));
        target.sendMessage(ComponentUtil.legacy("&aYour rank has been set to &f" + rank.getDisplayName()));

        Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> RankMenu.open(staff, target, holder.getPage()));
    }
}
