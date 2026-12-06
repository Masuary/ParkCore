package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.managers.RankManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinRankListener implements Listener {

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        RankManager.applyRank(event.getPlayer());
    }
}
