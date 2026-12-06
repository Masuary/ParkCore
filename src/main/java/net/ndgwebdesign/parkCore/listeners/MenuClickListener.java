package net.ndgwebdesign.parkCore.listeners;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.functions.UI.AdminMenu;
import net.ndgwebdesign.parkCore.functions.UI.AttractionMenu;
import net.ndgwebdesign.parkCore.functions.UI.ParkMenuHolder;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import java.util.Locale;

public class MenuClickListener implements Listener {

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof ParkMenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof ParkMenuHolder holder)) {
            return;
        }
        if (holder.getType() != ParkMenuHolder.MenuType.MAIN) {
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        String itemKey = holder.getSlotValue(event.getSlot());
        if (itemKey == null) {
            return;
        }

        ConfigurationSection item = ParkCore.getInstance().getMenuConfig()
                .getConfigurationSection("menu.items." + itemKey);
        if (item == null) {
            return;
        }

        String permission = item.getString("permission");
        if (permission != null && !permission.isEmpty() && !player.hasPermission(permission)) {
            player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return;
        }

        String action = item.getString("action", "").toUpperCase(Locale.ROOT);
        switch (action) {
            case "ATTRACTION_MENU" ->
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> AttractionMenu.open(player, null, 0));
            case "COMMAND" -> {
                String command = item.getString("command");
                if (command != null && !command.isBlank()) {
                    String trimmed = command.startsWith("/") ? command.substring(1) : command;
                    Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
                        if (player.isOnline()) {
                            player.closeInventory();
                            player.performCommand(trimmed);
                        }
                    });
                }
            }
            case "ADMIN_GUI" -> {
                if (!player.hasPermission("parkcore.admin.gui")) {
                    player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
                    return;
                }
                Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> AdminMenu.open(player));
            }
            default -> {
            }
        }
    }
}
