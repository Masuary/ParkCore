package net.ndgwebdesign.parkCore.functions.UI;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ParkMenuHolder implements InventoryHolder {

    public enum MenuType {
        MAIN,
        ATTRACTIONS,
        ADMIN,
        PLAYER_SELECT,
        RANK_ASSIGN,
        RANK_PERMISSION_SELECT,
        RANK_PERMISSION_EDIT,
        PLUGIN_FILTER
    }

    private final MenuType type;
    private Inventory inventory;
    private String rankName;
    private String regionName;
    private UUID targetPlayerUuid;
    private String targetPlayerName;
    private String pluginFilter;
    private String searchQuery;
    private int page;
    private final Map<Integer, String> slotValues = new HashMap<>();
    private final Map<Integer, String> slotActions = new HashMap<>();

    public ParkMenuHolder(MenuType type) {
        this.type = type;
    }

    public MenuType getType() {
        return type;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public String getRankName() {
        return rankName;
    }

    public ParkMenuHolder setRankName(String rankName) {
        this.rankName = rankName;
        return this;
    }

    public String getRegionName() {
        return regionName;
    }

    public ParkMenuHolder setRegionName(String regionName) {
        this.regionName = regionName;
        return this;
    }

    public UUID getTargetPlayerUuid() {
        return targetPlayerUuid;
    }

    public ParkMenuHolder setTargetPlayerUuid(UUID targetPlayerUuid) {
        this.targetPlayerUuid = targetPlayerUuid;
        return this;
    }

    public String getTargetPlayerName() {
        return targetPlayerName;
    }

    public ParkMenuHolder setTargetPlayerName(String targetPlayerName) {
        this.targetPlayerName = targetPlayerName;
        return this;
    }

    public String getPluginFilter() {
        return pluginFilter;
    }

    public ParkMenuHolder setPluginFilter(String pluginFilter) {
        this.pluginFilter = pluginFilter;
        return this;
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public ParkMenuHolder setSearchQuery(String searchQuery) {
        this.searchQuery = searchQuery;
        return this;
    }

    public int getPage() {
        return page;
    }

    public ParkMenuHolder setPage(int page) {
        this.page = page;
        return this;
    }

    public void putSlotValue(int slot, String value) {
        slotValues.put(slot, value);
    }

    public String getSlotValue(int slot) {
        return slotValues.get(slot);
    }

    public void putSlotAction(int slot, String action) {
        slotActions.put(slot, action);
    }

    public String getSlotAction(int slot) {
        return slotActions.get(slot);
    }
}
