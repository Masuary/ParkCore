package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.functions.UI.ParkMenuHolder;
import net.ndgwebdesign.parkCore.functions.UI.PluginFilterMenu;
import net.ndgwebdesign.parkCore.functions.UI.RankPermissionMenu;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.objects.Rank;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import net.ndgwebdesign.parkCore.utils.PermissionSearchSession;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public class RankPermissionMenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ParkMenuHolder holder)) {
            return;
        }
        if (holder.getType() != ParkMenuHolder.MenuType.RANK_PERMISSION_EDIT) {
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

        Rank rank = RankManager.getRank(holder.getRankName());
        if (rank == null) {
            player.sendMessage(ComponentUtil.legacy("&cRank no longer exists."));
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> player.closeInventory());
            return;
        }

        String action = holder.getSlotAction(event.getSlot());
        if (action == null) {
            return;
        }

        switch (action) {
            case RankPermissionMenu.ACTION_PREV ->
                    reopenView(player, rank, holder, holder.getPage() - 1);
            case RankPermissionMenu.ACTION_NEXT ->
                    reopenView(player, rank, holder, holder.getPage() + 1);
            case RankPermissionMenu.ACTION_SEARCH ->
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
                        if (player.isOnline()) {
                            player.closeInventory();
                            PermissionSearchSession.start(player, rank);
                        }
                    });
            case RankPermissionMenu.ACTION_FILTER ->
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> PluginFilterMenu.open(player, rank, 0));
            case RankPermissionMenu.ACTION_CLEAR_FILTER ->
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> RankPermissionMenu.open(player, rank, 0));
            case RankPermissionMenu.ACTION_TOGGLE_PERM -> {
                String perm = holder.getSlotValue(event.getSlot());
                if (perm == null) {
                    return;
                }
                if (rank.hasDirectPermission(perm)) {
                    RankManager.removePermission(rank.getName(), perm);
                } else {
                    RankManager.addPermission(rank.getName(), perm);
                }
                reopenView(player, rank, holder, holder.getPage());
            }
            default -> {
            }
        }
    }

    private static void reopenView(Player player, Rank rank, ParkMenuHolder holder, int targetPage) {
        String pluginFilter = holder.getPluginFilter();
        String searchQuery = holder.getSearchQuery();
        Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
            if (!player.isOnline()) {
                return;
            }
            if (pluginFilter != null && !pluginFilter.isEmpty()) {
                RankPermissionMenu.openFiltered(player, rank, pluginFilter, targetPage);
            } else if (searchQuery != null && !searchQuery.isEmpty()) {
                RankPermissionMenu.openSearch(player, rank, searchQuery, targetPage);
            } else {
                RankPermissionMenu.open(player, rank, targetPage);
            }
        });
    }
}
