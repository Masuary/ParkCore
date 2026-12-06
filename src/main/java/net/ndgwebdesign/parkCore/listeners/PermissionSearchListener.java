package net.ndgwebdesign.parkCore.listeners;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.functions.UI.RankPermissionMenu;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.objects.Rank;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import net.ndgwebdesign.parkCore.utils.PermissionSearchSession;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class PermissionSearchListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!PermissionSearchSession.isSearching(player)) {
            return;
        }

        event.setCancelled(true);

        String message = ComponentUtil.plain(event.message()).trim();
        String rankName = PermissionSearchSession.getRankName(player);
        PermissionSearchSession.stop(player);

        if (message.equalsIgnoreCase("cancel")) {
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
                if (!player.isOnline()) {
                    return;
                }
                player.sendMessage(ComponentUtil.legacy("&cSearch cancelled."));
                Rank rank = RankManager.getRank(rankName);
                if (rank != null && player.hasPermission("parkcore.rank.permission")) {
                    RankPermissionMenu.open(player, rank, 0);
                }
            });
            return;
        }

        Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
            if (!player.isOnline() || !player.hasPermission("parkcore.rank.permission")) {
                return;
            }
            Rank rank = RankManager.getRank(rankName);
            if (rank == null) {
                player.sendMessage(ComponentUtil.legacy("&cRank no longer exists."));
                return;
            }
            RankPermissionMenu.openSearch(player, rank, message, 0);
        });
    }
}
