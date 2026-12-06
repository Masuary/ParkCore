package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.functions.UI.AttractionMenu;
import net.ndgwebdesign.parkCore.managers.AttractionConfigManager;
import net.ndgwebdesign.parkCore.managers.AttractionManager;
import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.SignChangeEvent;

public class AttractionSignCreateListener implements Listener {

    @EventHandler
    public void onSignCreate(SignChangeEvent event) {
        String line0 = ComponentUtil.plain(event.line(0)).trim();
        String line1 = ComponentUtil.plain(event.line(1)).trim();
        String line2 = ComponentUtil.plain(event.line(2)).trim();

        if (!line0.equalsIgnoreCase("[parkcore]")) {
            return;
        }
        if (!line1.equalsIgnoreCase("attraction")) {
            return;
        }

        Player player = event.getPlayer();
        if (!player.hasPermission("parkcore.sign.create")) {
            event.setCancelled(true);
            player.sendMessage(ComponentUtil.legacy("&cYou don't have permission to create ParkCore status signs."));
            return;
        }

        if (line2.isEmpty()) {
            player.sendMessage(ComponentUtil.legacy("&cSpecify an attraction name on line 3."));
            return;
        }

        Attraction attraction = AttractionManager.getAttraction(line2);
        if (attraction == null) {
            player.sendMessage(ComponentUtil.legacy("&cAttraction &e" + line2 + " &cdoes not exist."));
            return;
        }

        event.line(0, ComponentUtil.legacy("&6[ParkCore]"));
        event.line(1, ComponentUtil.legacy("&eAttraction"));
        event.line(2, ComponentUtil.legacy("&f" + attraction.getName()));
        event.line(3, ComponentUtil.legacy(AttractionMenu.formatStatus(attraction.getStatus())));

        Attraction.SignPosition signPos = Attraction.SignPosition.fromLocation(event.getBlock().getLocation());
        if (attraction.addSign(signPos)) {
            AttractionConfigManager.saveSigns(attraction.getRegion(), attraction.getName(), attraction.getSigns());
        }

        player.sendMessage(ComponentUtil.legacy("&aAttraction status sign linked to &e" + attraction.getName() + "&a."));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSignBreak(BlockBreakEvent event) {
        if (!(event.getBlock().getState() instanceof Sign)) {
            return;
        }
        Attraction.SignPosition pos = Attraction.SignPosition.fromLocation(event.getBlock().getLocation());
        if (pos == null) {
            return;
        }
        for (Attraction attraction : AttractionManager.getAll()) {
            if (attraction.removeSign(pos)) {
                AttractionConfigManager.saveSigns(attraction.getRegion(), attraction.getName(), attraction.getSigns());
            }
        }
    }
}
