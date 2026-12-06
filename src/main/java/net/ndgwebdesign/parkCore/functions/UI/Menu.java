package net.ndgwebdesign.parkCore.functions.UI;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class Menu {

    private Menu() {
    }

    public static void openMainMenu(Player player) {
        ParkCore plugin = ParkCore.getInstance();
        FileConfiguration config = plugin.getMenuConfig();
        String title = config.getString("menu.title", "&8Park Menu");
        int rawSize = config.getInt("menu.size", 27);
        int size = normalizeSize(rawSize);

        ParkMenuHolder holder = new ParkMenuHolder(ParkMenuHolder.MenuType.MAIN);
        Inventory inv = Bukkit.createInventory(holder, size, ComponentUtil.legacy(title));
        holder.setInventory(inv);

        ConfigurationSection items = config.getConfigurationSection("menu.items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection item = items.getConfigurationSection(key);
                if (item == null) {
                    continue;
                }

                String permission = item.getString("permission");
                if (permission != null && !permission.isEmpty() && !player.hasPermission(permission)) {
                    continue;
                }

                String materialName = item.getString("material", "STONE");
                Material material = Material.matchMaterial(materialName);
                if (material == null || !material.isItem() || material == Material.AIR) {
                    plugin.getLogger().warning("Invalid menu item material '" + materialName + "' for key '" + key + "'");
                    continue;
                }

                int slot = item.getInt("slot", -1);
                if (slot < 0 || slot >= size) {
                    plugin.getLogger().warning("Out-of-bounds menu slot " + slot + " for key '" + key + "'");
                    continue;
                }

                ItemStack stack = new ItemStack(material);
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    meta.displayName(ComponentUtil.itemText(item.getString("name", "&f" + key)));
                    meta.lore(ComponentUtil.itemLore(item.getStringList("lore")));
                    stack.setItemMeta(meta);
                }

                inv.setItem(slot, stack);
                holder.putSlotValue(slot, key);
                holder.putSlotAction(slot, item.getString("action", ""));
            }
        }

        player.openInventory(inv);
    }

    private static int normalizeSize(int size) {
        if (size < 9) {
            return 9;
        }
        if (size > 54) {
            return 54;
        }
        return ((size + 8) / 9) * 9;
    }
}
