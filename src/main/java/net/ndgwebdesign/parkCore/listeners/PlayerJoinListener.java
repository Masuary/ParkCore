package net.ndgwebdesign.parkCore.listeners;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.audio.AudioManager;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class PlayerJoinListener implements Listener {

    private static final String MENU_ITEM_KEY = "park_menu_item";

    public static NamespacedKey getMenuItemKey() {
        return new NamespacedKey(ParkCore.getInstance(), MENU_ITEM_KEY);
    }

    public static boolean isParkMenuItem(ItemStack item) {
        if (item == null || item.getType() != Material.NETHER_STAR) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        return meta.getPersistentDataContainer().has(getMenuItemKey(), PersistentDataType.BYTE);
    }

    public static ItemStack createParkMenuItem() {
        ItemStack star = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = star.getItemMeta();
        if (meta != null) {
            meta.displayName(ComponentUtil.itemText("&6Park Menu"));
            meta.lore(ComponentUtil.itemLore(List.of("&7Right-click to open the Park Menu")));
            meta.getPersistentDataContainer().set(getMenuItemKey(), PersistentDataType.BYTE, (byte) 1);
            star.setItemMeta(meta);
        }
        return star;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        giveMenuItemIfMissing(player);

        ParkCore plugin = ParkCore.getInstance();
        if (plugin.getConfig().getBoolean("audio.send_join_message", true)
                && player.hasPermission("parkcore.audio.use")) {
            String audioUrl = AudioManager.getClientUrl(player.getUniqueId());
            String template = plugin.getConfig().getString(
                    "audio.join_message",
                    "&aConnect to audio server: &e{audio_url}"
            );
            String formatted = (template == null ? "&aConnect to audio server: &e{audio_url}" : template)
                    .replace("{audio_url}", audioUrl);
            Component message = ComponentUtil.legacy(formatted)
                    .clickEvent(ClickEvent.openUrl(audioUrl));
            player.sendMessage(message);
        }
    }

    private static void giveMenuItemIfMissing(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (ItemStack item : inventory.getContents()) {
            if (isParkMenuItem(item)) {
                return;
            }
        }

        ItemStack menuItem = createParkMenuItem();
        ItemStack slot4 = inventory.getItem(4);
        if (slot4 == null || slot4.getType().isAir()) {
            inventory.setItem(4, menuItem);
        } else {
            inventory.addItem(menuItem);
        }
    }
}
