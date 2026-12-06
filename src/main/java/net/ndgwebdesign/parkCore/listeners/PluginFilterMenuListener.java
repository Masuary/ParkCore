package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.functions.UI.ParkMenuHolder;
import net.ndgwebdesign.parkCore.functions.UI.PluginFilterMenu;
import net.ndgwebdesign.parkCore.functions.UI.RankPermissionMenu;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.objects.Rank;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public class PluginFilterMenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ParkMenuHolder holder)) {
            return;
        }
        if (holder.getType() != ParkMenuHolder.MenuType.PLUGIN_FILTER) {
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
            case PluginFilterMenu.ACTION_PREV ->
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(),
                            () -> PluginFilterMenu.open(player, rank, holder.getPage() - 1));
            case PluginFilterMenu.ACTION_NEXT ->
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(),
                            () -> PluginFilterMenu.open(player, rank, holder.getPage() + 1));
            case PluginFilterMenu.ACTION_ALL ->
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(),
                            () -> RankPermissionMenu.open(player, rank, 0));
            case PluginFilterMenu.ACTION_SELECT_PLUGIN -> {
                String pluginPrefix = holder.getSlotValue(event.getSlot());
                if (pluginPrefix != null) {
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(),
                            () -> RankPermissionMenu.openFiltered(player, rank, pluginPrefix, 0));
                }
            }
            default -> {
            }
        }
    }
}
