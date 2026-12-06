package net.ndgwebdesign.parkCore.functions.UI;

import net.ndgwebdesign.parkCore.managers.AttractionConfigManager;
import net.ndgwebdesign.parkCore.managers.AttractionManager;
import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.objects.AttractionStatus;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class AttractionMenu {

    public static final String ACTION_REGION = "REGION";
    public static final String ACTION_ATTRACTION = "ATTRACTION";
    public static final String ACTION_PREV = "PREV";
    public static final String ACTION_NEXT = "NEXT";

    private static final int SIZE = 54;
    private static final int ATTRACTIONS_PER_PAGE = 36;

    private AttractionMenu() {
    }

    public static void open(Player player, String selectedRegion) {
        open(player, selectedRegion, 0);
    }

    public static void open(Player player, String selectedRegion, int page) {
        List<String> regions = AttractionConfigManager.getRegions();
        if (regions.isEmpty()) {
            player.sendMessage(ComponentUtil.legacy("&cNo attractions have been configured yet."));
            return;
        }

        String activeRegion = selectedRegion;
        if (activeRegion == null || regions.stream().noneMatch(r -> r.equalsIgnoreCase(selectedRegion))) {
            activeRegion = regions.get(0);
        }

        List<String> attractions = AttractionConfigManager.getAttractions(activeRegion);
        int maxPage = Math.max(1, (int) Math.ceil((double) attractions.size() / ATTRACTIONS_PER_PAGE));
        int clampedPage = Math.max(0, Math.min(page, maxPage - 1));

        ParkMenuHolder holder = new ParkMenuHolder(ParkMenuHolder.MenuType.ATTRACTIONS)
                .setRegionName(activeRegion)
                .setPage(clampedPage);
        String title = "&6Attractions &8- &e" + activeRegion + (maxPage > 1 ? " &7(" + (clampedPage + 1) + "/" + maxPage + ")" : "");
        Inventory inv = Bukkit.createInventory(holder, SIZE, ComponentUtil.legacy(title));
        holder.setInventory(inv);

        int slot = 0;
        for (String region : regions) {
            if (slot >= 9) {
                break;
            }
            ItemStack item = new ItemStack(
                    region.equalsIgnoreCase(activeRegion) ? Material.GOLD_BLOCK : Material.NAME_TAG);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(ComponentUtil.itemText("&e" + region));
                meta.lore(ComponentUtil.itemLore(List.of("&7Click to view attractions", "&7in this region")));
                item.setItemMeta(meta);
            }
            inv.setItem(slot, item);
            holder.putSlotAction(slot, ACTION_REGION);
            holder.putSlotValue(slot, region);
            slot++;
        }

        int start = clampedPage * ATTRACTIONS_PER_PAGE;
        int end = Math.min(start + ATTRACTIONS_PER_PAGE, attractions.size());
        int attractionSlot = 9;

        for (int i = start; i < end; i++) {
            String name = attractions.get(i);
            Attraction attraction = AttractionManager.getAttraction(name);
            AttractionStatus status = attraction != null ? attraction.getStatus() : AttractionStatus.CLOSED;

            Material mat = switch (status) {
                case OPEN -> Material.LIME_CONCRETE;
                case CLOSED -> Material.RED_CONCRETE;
                case MAINTENANCE -> Material.ORANGE_CONCRETE;
                case TESTING -> Material.LIGHT_BLUE_CONCRETE;
            };

            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(ComponentUtil.itemText("&e" + name));
                meta.lore(ComponentUtil.itemLore(List.of(
                        "&7Status: " + formatStatus(status),
                        "",
                        "&aLeft-click &7to warp to this attraction.")));
                item.setItemMeta(meta);
            }

            inv.setItem(attractionSlot, item);
            holder.putSlotAction(attractionSlot, ACTION_ATTRACTION);
            holder.putSlotValue(attractionSlot, name);
            attractionSlot++;
        }

        if (clampedPage > 0) {
            inv.setItem(45, navItem("&ePrevious Page"));
            holder.putSlotAction(45, ACTION_PREV);
        }
        if (clampedPage + 1 < maxPage) {
            inv.setItem(53, navItem("&eNext Page"));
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

    public static String formatStatus(AttractionStatus status) {
        if (status == null) {
            return "&7UNKNOWN";
        }
        return switch (status) {
            case OPEN -> "&aOPEN";
            case CLOSED -> "&cCLOSED";
            case MAINTENANCE -> "&6MAINTENANCE";
            case TESTING -> "&bTESTING";
        };
    }
}
