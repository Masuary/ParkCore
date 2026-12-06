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

public final class RankMenu {

    public static final String ACTION_RANK = "RANK";
    public static final String ACTION_PREV = "PREV";
    public static final String ACTION_NEXT = "NEXT";

    private static final int ITEMS_PER_PAGE = 45;

    private RankMenu() {
    }

    public static void open(Player staff, Player target) {
        open(staff, target, 0);
    }

    public static void open(Player staff, Player target, int page) {
        List<Rank> ranks = RankManager.getAllRanks();
        int maxPage = Math.max(1, (int) Math.ceil((double) ranks.size() / ITEMS_PER_PAGE));
        int clampedPage = Math.max(0, Math.min(page, maxPage - 1));

        ParkMenuHolder holder = new ParkMenuHolder(ParkMenuHolder.MenuType.RANK_ASSIGN)
                .setTargetPlayerUuid(target.getUniqueId())
                .setTargetPlayerName(target.getName())
                .setPage(clampedPage);
        String title = "&8Rank Menu &7- &e" + target.getName()
                + (maxPage > 1 ? " &7(" + (clampedPage + 1) + "/" + maxPage + ")" : "");
        Inventory inv = Bukkit.createInventory(holder, 54, ComponentUtil.legacy(title));
        holder.setInventory(inv);

        Rank current = RankManager.getPlayerRank(target);

        int start = clampedPage * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, ranks.size());
        int slot = 0;

        for (int i = start; i < end; i++) {
            Rank rank = ranks.get(i);
            boolean isCurrent = current != null && current.getName().equalsIgnoreCase(rank.getName());

            ItemStack item = new ItemStack(isCurrent ? Material.LIME_WOOL : Material.PAPER);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(ComponentUtil.itemText(rank.getDisplayName()));
                meta.lore(ComponentUtil.itemLore(List.of(
                        "&7Rank ID: &f" + rank.getName(),
                        "&7Prefix: &f" + rank.getPrefix(),
                        isCurrent ? "&aCurrently active" : "&7Not active",
                        "",
                        "&aLeft-click: &7Assign rank",
                        "&eRight-click: &7Edit permissions")));
                item.setItemMeta(meta);
            }

            inv.setItem(slot, item);
            holder.putSlotAction(slot, ACTION_RANK);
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

        staff.openInventory(inv);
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
