package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.functions.UI.ParkMenuHolder;
import net.ndgwebdesign.parkCore.functions.UI.PlayerSelectMenu;
import net.ndgwebdesign.parkCore.functions.UI.RankMenu;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.UUID;

public class PlayerSelectMenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player staff)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ParkMenuHolder holder)) {
            return;
        }
        if (holder.getType() != ParkMenuHolder.MenuType.PLAYER_SELECT) {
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

        if (PlayerSelectMenu.ACTION_PREV.equals(action)) {
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> PlayerSelectMenu.open(staff, holder.getPage() - 1));
            return;
        }
        if (PlayerSelectMenu.ACTION_NEXT.equals(action)) {
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> PlayerSelectMenu.open(staff, holder.getPage() + 1));
            return;
        }
        if (!PlayerSelectMenu.ACTION_SELECT_PLAYER.equals(action)) {
            return;
        }

        String uuidRaw = holder.getSlotValue(event.getSlot());
        if (uuidRaw == null) {
            return;
        }

        Player target;
        try {
            target = Bukkit.getPlayer(UUID.fromString(uuidRaw));
        } catch (IllegalArgumentException e) {
            return;
        }

        if (target == null || !target.isOnline()) {
            staff.sendMessage(ComponentUtil.legacy("&cPlayer is no longer online."));
            Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> PlayerSelectMenu.open(staff, holder.getPage()));
            return;
        }

        Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> RankMenu.open(staff, target, 0));
    }
}
