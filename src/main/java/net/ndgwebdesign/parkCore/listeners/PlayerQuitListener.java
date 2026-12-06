package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.audio.AudioManager;
import net.ndgwebdesign.parkCore.commands.sub.AudioCommand;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.managers.RidePanelConfirmationManager;
import net.ndgwebdesign.parkCore.utils.PermissionSearchSession;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class PlayerQuitListener implements Listener {

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        RankManager.handleQuit(player);
        AudioManager.handleQuit(uuid);
        AudioCommand.handleQuit(uuid);
        PermissionSearchSession.clear(uuid);
        RidePanelConfirmationManager.remove(uuid);
    }
}
