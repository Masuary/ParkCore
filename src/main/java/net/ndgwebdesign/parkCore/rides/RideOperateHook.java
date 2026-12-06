package net.ndgwebdesign.parkCore.rides;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class RideOperateHook {

    public boolean isEnabled() {
        return Bukkit.getPluginManager().isPluginEnabled("RideOperate");
    }

    public void createPanel(Player player, String attractionName) {
        if (player == null || !player.isOnline() || !isEnabled()) {
            return;
        }
        Bukkit.dispatchCommand(player, "createpanel " + attractionName);
    }
}
