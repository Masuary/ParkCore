package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.audio.AudioManager;
import net.ndgwebdesign.parkCore.audio.AudioRegion;
import net.ndgwebdesign.parkCore.audio.AudioRegionManager;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.Objects;
import java.util.UUID;

public class AudioRegionListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) {
            return;
        }

        if (Objects.equals(from.getWorld(), to.getWorld())
                && from.getBlockX() == to.getBlockX()
                && from.getBlockY() == to.getBlockY()
                && from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        handleTransition(event.getPlayer(), from, to);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Location to = event.getTo();
        if (to == null) {
            return;
        }
        handleTransition(event.getPlayer(), event.getFrom(), to);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        handleTransition(player, null, player.getLocation());
    }

    private void handleTransition(Player player, Location from, Location to) {
        UUID uuid = player.getUniqueId();
        AudioRegion oldRegion = from != null ? AudioRegionManager.findRegion(from) : null;
        AudioRegion newRegion = AudioRegionManager.findRegion(to);
        String activeRegion = AudioManager.getActiveRegion(uuid);

        if (newRegion == null) {
            if (oldRegion != null || activeRegion != null) {
                AudioManager.clearActiveRegion(uuid);
                AudioManager.stopPlayAtSiteAsync(uuid)
                        .whenComplete((ignored, error) -> runIfOnline(player,
                                () -> player.sendMessage(ComponentUtil.legacy("&cLeaving audio region."))));
            }
            return;
        }

        if (newRegion.getName().equalsIgnoreCase(activeRegion)) {
            return;
        }

        AudioManager.setActiveRegion(uuid, newRegion.getName());
        String audioUrl = newRegion.getAudioUrl();
        if (audioUrl != null && !audioUrl.isBlank()) {
            AudioManager.sendPlayToSiteAsync(uuid, audioUrl, newRegion.isLoop())
                    .whenComplete((sent, error) -> runIfOnline(player, () -> {
                        if (error != null || !Boolean.TRUE.equals(sent)) {
                            player.sendMessage(ComponentUtil.legacy("&cCould not start region audio on the site."));
                            return;
                        }
                        player.sendMessage(ComponentUtil.legacy("&aEntering audio region &e" + newRegion.getName() + "&a."));
                    }));
        } else {
            player.sendMessage(ComponentUtil.legacy("&aEntering audio region &e" + newRegion.getName() + "&a."));
        }
    }

    private static void runIfOnline(Player player, Runnable action) {
        ParkCore plugin = ParkCore.getInstance();
        if (plugin == null || !plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                action.run();
            }
        });
    }
}
