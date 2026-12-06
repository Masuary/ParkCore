package net.ndgwebdesign.parkCore.functions.UI;

import net.ndgwebdesign.parkCore.managers.RankManager;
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
import java.util.Locale;
import java.util.Set;

public final class RankPermissionMenu {

    public static final String ACTION_TOGGLE_PERM = "TOGGLE_PERM";
    public static final String ACTION_SEARCH = "SEARCH";
    public static final String ACTION_FILTER = "FILTER";
    public static final String ACTION_CLEAR_FILTER = "CLEAR_FILTER";
    public static final String ACTION_PREV = "PREV";
    public static final String ACTION_NEXT = "NEXT";

    private static final int ITEMS_PER_PAGE = 45;

    private RankPermissionMenu() {
    }

    public static void open(Player player, Rank rank, int page) {
        openInternal(player, rank, PermissionUtil.getAllPermissions(), page, null, null);
    }

    public static void openFiltered(Player player, Rank rank, String plugin, int page) {
        List<String> filtered = PermissionUtil.getAllPermissions().stream()
                .filter(perm -> PermissionUtil.getPluginFromPermission(perm).equalsIgnoreCase(plugin))
                .toList();
        openInternal(player, rank, filtered, page, plugin, null);
    }

    public static void openSearch(Player player, Rank rank, String query, int page) {
        String lowerQuery = query == null ? "" : query.toLowerCase(Locale.ROOT);
        List<String> filtered = PermissionUtil.getAllPermissions().stream()
                .filter(perm -> perm.toLowerCase(Locale.ROOT).contains(lowerQuery))
                .toList();
        openInternal(player, rank, filtered, page, null, query);
    }

    private static void openInternal(Player player, Rank rank, List<String> perms, int page,
            String pluginFilter, String searchQuery) {
        int maxPage = Math.max(1, (int) Math.ceil((double) perms.size() / ITEMS_PER_PAGE));
        int clampedPage = Math.max(0, Math.min(page, maxPage - 1));

        StringBuilder title = new StringBuilder("&8Perms: &e")
                .append(rank.getName())
                .append(" &7(").append(clampedPage + 1).append('/').append(maxPage).append(')');
        if (pluginFilter != null && !pluginFilter.isEmpty()) {
            String shortFilter = pluginFilter.length() > 10 ? pluginFilter.substring(0, 10) : pluginFilter;
            title.append(" &8[").append(shortFilter).append(']');
        } else if (searchQuery != null && !searchQuery.isEmpty()) {
            String shortQuery = searchQuery.length() > 10 ? searchQuery.substring(0, 10) : searchQuery;
            title.append(" &8[?").append(shortQuery).append(']');
        }

        ParkMenuHolder holder = new ParkMenuHolder(ParkMenuHolder.MenuType.RANK_PERMISSION_EDIT)
                .setRankName(rank.getName())
                .setPage(clampedPage)
                .setPluginFilter(pluginFilter)
                .setSearchQuery(searchQuery);

        Inventory inv = Bukkit.createInventory(holder, 54, ComponentUtil.legacy(title.toString()));
        holder.setInventory(inv);

        Set<String> effectivePerms = RankManager.getAllPermissions(rank);
        int start = clampedPage * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, perms.size());
        int slot = 0;

        for (int i = start; i < end; i++) {
            String perm = perms.get(i);
            boolean direct = rank.hasDirectPermission(perm);
            boolean inherited = !direct && effectivePerms.contains(perm);

            Material mat = direct ? Material.LIME_DYE : (inherited ? Material.LIGHT_BLUE_DYE : Material.RED_DYE);
            String prefix = direct ? "&a[ON] " : (inherited ? "&b[INHERITED] " : "&c[OFF] ");
            String statusLine = direct ? "&aON (direct)" : (inherited ? "&bON (inherited)" : "&cOFF");

            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(ComponentUtil.itemText(prefix + perm));
                meta.lore(ComponentUtil.itemLore(List.of(
                        "&7Status: " + statusLine,
                        "",
                        direct ? "&eClick to remove direct permission" : "&eClick to add direct permission")));
                item.setItemMeta(meta);
            }

            inv.setItem(slot, item);
            holder.putSlotAction(slot, ACTION_TOGGLE_PERM);
            holder.putSlotValue(slot, perm);
            slot++;
        }

        inv.setItem(48, button(Material.COMPASS, "&eSearch", List.of("&7Filter permissions by text")));
        holder.putSlotAction(48, ACTION_SEARCH);

        if ((pluginFilter != null && !pluginFilter.isEmpty()) || (searchQuery != null && !searchQuery.isEmpty())) {
            inv.setItem(49, button(Material.BARRIER, "&cReset Filter", List.of("&7Show all permissions")));
            holder.putSlotAction(49, ACTION_CLEAR_FILTER);
        }

        inv.setItem(50, button(Material.CHEST, "&eFilter by Plugin", List.of("&7Filter permissions by plugin prefix")));
        holder.putSlotAction(50, ACTION_FILTER);

        if (clampedPage > 0) {
            inv.setItem(45, button(Material.ARROW, "&ePrevious", List.of()));
            holder.putSlotAction(45, ACTION_PREV);
        }
        if (clampedPage + 1 < maxPage) {
            inv.setItem(53, button(Material.ARROW, "&eNext", List.of()));
            holder.putSlotAction(53, ACTION_NEXT);
        }

        player.openInventory(inv);
    }

    private static ItemStack button(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(ComponentUtil.itemText(name));
            if (!lore.isEmpty()) {
                meta.lore(ComponentUtil.itemLore(lore));
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
