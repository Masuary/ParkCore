package net.ndgwebdesign.parkCore.functions.UI;

import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class AdminMenu {

    public static final String ACTION_ASSIGN_RANK = "ASSIGN_RANK";
    public static final String ACTION_RANK_PERMISSIONS = "RANK_PERMISSIONS";

    private AdminMenu() {
    }

    public static void open(Player player) {
        ParkMenuHolder holder = new ParkMenuHolder(ParkMenuHolder.MenuType.ADMIN);
        Inventory inv = Bukkit.createInventory(holder, 27, ComponentUtil.legacy("&cAdmin Menu"));
        holder.setInventory(inv);

        ItemStack playerRanks = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta prMeta = playerRanks.getItemMeta();
        if (prMeta != null) {
            prMeta.displayName(ComponentUtil.itemText("&eAssign Rank"));
            prMeta.lore(ComponentUtil.itemLore(List.of("&7Select a player to change their rank")));
            playerRanks.setItemMeta(prMeta);
        }
        inv.setItem(11, playerRanks);
        holder.putSlotAction(11, ACTION_ASSIGN_RANK);

        ItemStack rankPerms = new ItemStack(Material.BOOK);
        ItemMeta rpMeta = rankPerms.getItemMeta();
        if (rpMeta != null) {
            rpMeta.displayName(ComponentUtil.itemText("&bRank Permissions"));
            rpMeta.lore(ComponentUtil.itemLore(List.of("&7Manage permissions per rank")));
            rankPerms.setItemMeta(rpMeta);
        }
        inv.setItem(15, rankPerms);
        holder.putSlotAction(15, ACTION_RANK_PERMISSIONS);

        player.openInventory(inv);
    }
}
