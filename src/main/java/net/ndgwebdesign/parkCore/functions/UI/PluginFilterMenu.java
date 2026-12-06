package net.ndgwebdesign.parkCore.functions.UI;

import net.ndgwebdesign.parkCore.objects.Rank;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import net.ndgwebdesign.parkCore.utils.PermissionUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class PluginFilterMenu {

    public static final String ACTION_SELECT_PLUGIN = "SELECT_PLUGIN";
    public static final String ACTION_ALL = "ALL";
    public static final String ACTION_PREV = "PREV";
    public static final String ACTION_NEXT = "NEXT";

    private static final int ITEMS_PER_PAGE = 45;

    private PluginFilterMenu() {
    }

    public static void open(Player player, Rank rank) {
        open(player, rank, 0);
    }

    public static void open(Player player, Rank rank, int page) {
        List<String> plugins = PermissionUtil.getAllPermissions().stream()
                .map(PermissionUtil::getPluginFromPermission)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        int maxPage = Math.max(1, (int) Math.ceil((double) plugins.size() / ITEMS_PER_PAGE));
        int clampedPage = Math.max(0, Math.min(page, maxPage - 1));

        ParkMenuHolder holder = new ParkMenuHolder(ParkMenuHolder.MenuType.PLUGIN_FILTER)
                .setRankName(rank.getName())
                .setPage(clampedPage);
        String title = "&8Filter Plugin: &e" + rank.getName()
                + (maxPage > 1 ? " &7(" + (clampedPage + 1) + "/" + maxPage + ")" : "");
        Inventory inv = Bukkit.createInventory(holder, 54, ComponentUtil.legacy(title));
        holder.setInventory(inv);

        int start = clampedPage * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, plugins.size());
        int slot = 0;

        for (int i = start; i < end; i++) {
            String pluginName = plugins.get(i);
            ItemStack item = new ItemStack(Material.BOOK);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(ComponentUtil.itemText("&e" + pluginName));
                meta.lore(ComponentUtil.itemLore(List.of("&7Click to show permissions for this prefix")));
                item.setItemMeta(meta);
            }
            inv.setItem(slot, item);
            holder.putSlotAction(slot, ACTION_SELECT_PLUGIN);
            holder.putSlotValue(slot, pluginName);
            slot++;
        }

        ItemStack back = new ItemStack(Material.BARRIER);
        ItemMeta backMeta = back.getItemMeta();
        if (backMeta != null) {
            backMeta.displayName(ComponentUtil.itemText("&cShow All Permissions"));
            back.setItemMeta(backMeta);
        }
        inv.setItem(49, back);
        holder.putSlotAction(49, ACTION_ALL);

        if (clampedPage > 0) {
            inv.setItem(45, navItem("&ePrevious"));
            holder.putSlotAction(45, ACTION_PREV);
        }
        if (clampedPage + 1 < maxPage) {
            inv.setItem(53, navItem("&eNext"));
            holder.putSlotAction(53, ACTION_NEXT);
        }

        player.openInventory(inv);
    }

    private static ItemStack navItem(String name) {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(ComponentUtil.itemText(name));
            item.setItemMeta(meta);
        }
        return item;
    }
}
