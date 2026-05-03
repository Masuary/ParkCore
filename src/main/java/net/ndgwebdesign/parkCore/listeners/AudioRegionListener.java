package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.audio.AudioManager;
import net.ndgwebdesign.parkCore.audio.AudioRegion;
import net.ndgwebdesign.parkCore.audio.AudioRegionManager;
import net.ndgwebdesign.parkCore.ParkCore;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class AudioRegionListener implements Listener {

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }

        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        AudioRegion oldRegion = AudioRegionManager.findRegion(event.getFrom());
        AudioRegion newRegion = AudioRegionManager.findRegion(event.getTo());
        String currentRegion = AudioManager.getActiveRegion(uuid);

        // Exiting a region
        if (oldRegion != null && newRegion == null) {
            AudioManager.clearActiveRegion(uuid);
            AudioManager.stopPlayAtSiteAsync(uuid)
                    .whenComplete((ignored, error) -> ParkCore.getInstance().getServer().getScheduler()
                            .runTask(ParkCore.getInstance(), () -> player.sendMessage("§cLeaving audio region.")));
            return;
        }

        // Still in the same region
        if (newRegion != null && newRegion.name.equalsIgnoreCase(currentRegion)) {
            return;
        }

        // Entering a new region
        if (newRegion != null) {
            AudioManager.setActiveRegion(uuid, newRegion.name);
            if (newRegion.audioUrl != null && !newRegion.audioUrl.isBlank()) {
                AudioManager.sendPlayToSiteAsync(uuid, newRegion.audioUrl, newRegion.loop)
                        .whenComplete((sent, error) -> ParkCore.getInstance().getServer().getScheduler()
                                .runTask(ParkCore.getInstance(), () -> {
                                    if (error != null || !Boolean.TRUE.equals(sent)) {
                                        player.sendMessage("§cCould not start region audio on the site.");
                                        return;
                                    }

                                    player.sendMessage("§aEntering audio region §e" + newRegion.name + "§a.");
                                }));
            } else {
                ParkCore.getInstance().getServer().getScheduler()
                        .runTask(ParkCore.getInstance(),
                                () -> player.sendMessage("§aEntering audio region §e" + newRegion.name + "§a."));
            }
            return;
        }

        // Left region
        AudioManager.clearActiveRegion(uuid);
        AudioManager.stopPlayAtSiteAsync(uuid);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        AudioManager.clearActiveRegion(event.getPlayer().getUniqueId());
    }
}
