package net.ndgwebdesign.parkCore.functions.UI;

import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.objects.Rank;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class RankPermissionSelectMenu {

    public static final String ACTION_SELECT_RANK = "SELECT_RANK";
    public static final String ACTION_PREV = "PREV";
    public static final String ACTION_NEXT = "NEXT";

    private static final int ITEMS_PER_PAGE = 45;

    private RankPermissionSelectMenu() {
    }

    public static void open(Player player) {
        open(player, 0);
    }

    public static void open(Player player, int page) {
        List<Rank> ranks = RankManager.getAllRanks();
        int maxPage = Math.max(1, (int) Math.ceil((double) ranks.size() / ITEMS_PER_PAGE));
        int clampedPage = Math.max(0, Math.min(page, maxPage - 1));

        ParkMenuHolder holder = new ParkMenuHolder(ParkMenuHolder.MenuType.RANK_PERMISSION_SELECT)
                .setPage(clampedPage);
        String title = "&bSelect a Rank" + (maxPage > 1 ? " &7(" + (clampedPage + 1) + "/" + maxPage + ")" : "");
        Inventory inv = Bukkit.createInventory(holder, 54, ComponentUtil.legacy(title));
        holder.setInventory(inv);

        int start = clampedPage * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, ranks.size());
        int slot = 0;

        for (int i = start; i < end; i++) {
            Rank rank = ranks.get(i);
            ItemStack item = new ItemStack(Material.NAME_TAG);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(ComponentUtil.itemText(rank.getDisplayName()));
                meta.lore(ComponentUtil.itemLore(List.of(
                        "&7Rank ID: &f" + rank.getName(),
                        "&7Direct permissions: &f" + rank.getPermissions().size(),
                        "",
                        "&eClick to manage permissions")));
                item.setItemMeta(meta);
            }

            inv.setItem(slot, item);
            holder.putSlotAction(slot, ACTION_SELECT_RANK);
            holder.putSlotValue(slot, rank.getName());
            slot++;
        }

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
