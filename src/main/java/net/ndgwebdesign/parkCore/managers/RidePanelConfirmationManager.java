package net.ndgwebdesign.parkCore.managers;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RidePanelConfirmationManager {

    private static final Map<UUID, PendingPanelRequest> pending = new ConcurrentHashMap<>();

    private RidePanelConfirmationManager() {
    }

    public static void add(Player player, PendingPanelRequest request) {
        pending.put(player.getUniqueId(), request);
    }

    public static boolean has(Player player) {
        return pending.containsKey(player.getUniqueId());
    }

    public static PendingPanelRequest remove(Player player) {
        return pending.remove(player.getUniqueId());
    }

    public static void remove(UUID uuid) {
        pending.remove(uuid);
    }

    public static boolean removeIfMatch(UUID uuid, PendingPanelRequest expected) {
        return pending.remove(uuid, expected);
    }

    public static void clearAll() {
        pending.clear();
    }
}
