package net.ndgwebdesign.parkCore.utils;

import net.ndgwebdesign.parkCore.objects.Rank;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PermissionSearchSession {

    private static final Map<UUID, String> searching = new ConcurrentHashMap<>();

    private PermissionSearchSession() {
    }

    public static void start(Player player, Rank rank) {
        searching.put(player.getUniqueId(), rank.getName());
        player.sendMessage(ComponentUtil.legacy("&eType a search query in chat &7(or type &ccancel&7)."));
    }

    public static String getRankName(Player player) {
        return searching.get(player.getUniqueId());
    }

    public static boolean isSearching(Player player) {
        return searching.containsKey(player.getUniqueId());
    }

    public static void stop(Player player) {
        searching.remove(player.getUniqueId());
    }

    public static void clear(UUID uuid) {
        searching.remove(uuid);
    }

    public static void clearAll() {
        searching.clear();
    }
}
