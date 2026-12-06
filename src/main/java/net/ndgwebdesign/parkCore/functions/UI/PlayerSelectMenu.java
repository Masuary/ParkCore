package net.ndgwebdesign.parkCore.functions.UI;

import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PlayerSelectMenu {

    public static final String ACTION_SELECT_PLAYER = "SELECT_PLAYER";
    public static final String ACTION_PREV = "PREV";
    public static final String ACTION_NEXT = "NEXT";

    private static final int ITEMS_PER_PAGE = 45;

    private PlayerSelectMenu() {
    }

    public static void open(Player staff) {
        open(staff, 0);
    }

    public static void open(Player staff, int page) {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        players.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));

        int maxPage = Math.max(1, (int) Math.ceil((double) players.size() / ITEMS_PER_PAGE));
        int clampedPage = Math.max(0, Math.min(page, maxPage - 1));

        ParkMenuHolder holder = new ParkMenuHolder(ParkMenuHolder.MenuType.PLAYER_SELECT)
                .setPage(clampedPage);
        String title = "&eSelect a Player &7(" + (clampedPage + 1) + "/" + maxPage + ")";
        Inventory inv = Bukkit.createInventory(holder, 54, ComponentUtil.legacy(title));
        holder.setInventory(inv);

        int start = clampedPage * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, players.size());
        int slot = 0;

        for (int i = start; i < end; i++) {
            Player target = players.get(i);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            if (head.getItemMeta() instanceof SkullMeta meta) {
                meta.setOwningPlayer(target);
                meta.displayName(ComponentUtil.itemText("&e" + target.getName()));
                meta.lore(ComponentUtil.itemLore(List.of("&7Click to assign a rank")));
                head.setItemMeta(meta);
            }
            inv.setItem(slot, head);
            holder.putSlotAction(slot, ACTION_SELECT_PLAYER);
            holder.putSlotValue(slot, target.getUniqueId().toString());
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
