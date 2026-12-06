package net.ndgwebdesign.parkCore.managers;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.objects.Rank;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import net.ndgwebdesign.parkCore.utils.PermissionUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public final class RankManager {

    public static final String DEFAULT_RANK = "visitor";

    private static final Map<String, Rank> ranks = new LinkedHashMap<>();
    private static final Map<UUID, PermissionAttachment> attachments = new HashMap<>();

    private static File ranksFile;
    private static File playersFile;
    private static FileConfiguration ranksConfig;
    private static FileConfiguration playersConfig;

    private RankManager() {
    }

    public static void setup() {
        ParkCore plugin = ParkCore.getInstance();
        File folder = new File(plugin.getDataFolder(), "Ranks");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("Could not create Ranks directory: " + folder.getAbsolutePath());
        }

        ranksFile = new File(folder, "ranks.yml");
        playersFile = new File(folder, "players.yml");

        if (!ranksFile.exists()) {
            plugin.saveResource("Ranks/ranks.yml", false);
        }
        if (!playersFile.exists()) {
            plugin.saveResource("Ranks/players.yml", false);
        }

        ranksConfig = YamlConfiguration.loadConfiguration(ranksFile);
        playersConfig = YamlConfiguration.loadConfiguration(playersFile);

        loadRanks();
    }

    private static void loadRanks() {
        ranks.clear();
        ConfigurationSection section = ranksConfig.getConfigurationSection("ranks");
        boolean normalizedKeys = false;

        if (section != null) {
            List<String> keys = new ArrayList<>(section.getKeys(false));
            for (String key : keys) {
                String normalized = key.toLowerCase(Locale.ROOT);
                String path = "ranks." + key;
                Rank rank = new Rank(normalized);

                rank.setDisplayName(ComponentUtil.translateAmpersand(ranksConfig.getString(path + ".display_name", "&7" + normalized)));
                rank.setPrefix(ComponentUtil.translateAmpersand(ranksConfig.getString(path + ".prefix", "")));
                rank.setSuffix(ComponentUtil.translateAmpersand(ranksConfig.getString(path + ".suffix", "")));

                for (String perm : ranksConfig.getStringList(path + ".permissions")) {
                    String clean = PermissionUtil.normalizePermission(perm);
                    if (PermissionUtil.isValidPermission(clean)) {
                        rank.addPermissionDirect(clean);
                    }
                }

                for (String parent : ranksConfig.getStringList(path + ".inheritance")) {
                    if (parent != null && !parent.isBlank()) {
                        rank.addInheritance(parent.trim().toLowerCase(Locale.ROOT));
                    }
                }

                ranks.put(normalized, rank);

                if (!key.equals(normalized)) {
                    ranksConfig.set(path, null);
                    writeRankSection(rank);
                    normalizedKeys = true;
                }
            }
        }

        if (!ranks.containsKey(DEFAULT_RANK)) {
            Rank visitor = new Rank(DEFAULT_RANK);
            visitor.setDisplayName(ComponentUtil.translateAmpersand("&7Visitor"));
            visitor.setPrefix(ComponentUtil.translateAmpersand("&7[Visitor] "));
            visitor.setSuffix("");
            visitor.addPermissionDirect("parkcore.visitor");
            ranks.put(DEFAULT_RANK, visitor);
            writeRankSection(visitor);
            normalizedKeys = true;
        }

        if (normalizedKeys) {
            saveRanksFile();
        }
        PermissionUtil.invalidateCache();
    }

    public static boolean createRank(String name) {
        if (!ComponentUtil.isValidKey(name)) {
            return false;
        }
        String normalized = name.toLowerCase(Locale.ROOT);
        if (ranks.containsKey(normalized)) {
            return false;
        }

        Rank rank = new Rank(normalized);
        rank.setDisplayName(ComponentUtil.translateAmpersand("&7" + normalized));
        rank.setPrefix(ComponentUtil.translateAmpersand("&7[" + normalized + "] "));
        rank.setSuffix("");

        ranks.put(normalized, rank);
        writeRankSection(rank);
        saveRanksFile();
        PermissionUtil.invalidateCache();
        return true;
    }

    public static boolean deleteRank(String name) {
        if (name == null) {
            return false;
        }
        String normalized = name.toLowerCase(Locale.ROOT);
        if (DEFAULT_RANK.equals(normalized) || !ranks.containsKey(normalized)) {
            return false;
        }

        ranks.remove(normalized);
        ranksConfig.set("ranks." + normalized, null);

        for (Rank other : ranks.values()) {
            if (other.removeInheritance(normalized)) {
                writeRankSection(other);
            }
        }
        saveRanksFile();

        boolean playersChanged = false;
        ConfigurationSection playersSection = playersConfig.getConfigurationSection("players");
        if (playersSection != null) {
            for (String key : playersSection.getKeys(false)) {
                String assigned = playersConfig.getString("players." + key + ".rank", DEFAULT_RANK);
                if (normalized.equalsIgnoreCase(assigned)) {
                    playersConfig.set("players." + key + ".rank", DEFAULT_RANK);
                    playersChanged = true;
                }
            }
        }
        if (playersChanged) {
            savePlayersFile();
        }

        PermissionUtil.invalidateCache();
        refreshAllOnlinePlayers();
        return true;
    }

    public static Set<String> getAllPermissions(Rank rank) {
        if (rank == null) {
            return Collections.emptySet();
        }
        Set<String> perms = new LinkedHashSet<>();
        collectPermissions(rank, perms, new HashSet<>());
        return perms;
    }

    private static void collectPermissions(Rank rank, Set<String> perms, Set<String> visited) {
        if (rank == null || !visited.add(rank.getName())) {
            return;
        }
        perms.addAll(rank.getPermissions());
        for (String parent : rank.getInheritance()) {
            Rank parentRank = getRank(parent);
            if (parentRank != null) {
                collectPermissions(parentRank, perms, visited);
            }
        }
    }

    public static boolean inheritsFrom(Rank rank, String ancestorRankName) {
        if (rank == null || ancestorRankName == null) {
            return false;
        }
        String target = ancestorRankName.toLowerCase(Locale.ROOT);
        return inheritsFromInternal(rank, target, new HashSet<>());
    }

    private static boolean inheritsFromInternal(Rank rank, String target, Set<String> visited) {
        if (rank == null || !visited.add(rank.getName())) {
            return false;
        }
        if (rank.getName().equals(target)) {
            return true;
        }
        for (String parent : rank.getInheritance()) {
            if (inheritsFromInternal(getRank(parent), target, visited)) {
                return true;
            }
        }
        return false;
    }

    public static boolean addPermission(String rankName, String permission) {
        Rank rank = getRank(rankName);
        if (rank == null) {
            return false;
        }
        String clean = PermissionUtil.normalizePermission(permission);
        if (!PermissionUtil.isValidPermission(clean)) {
            return false;
        }

        if (!rank.addPermissionDirect(clean)) {
            return false;
        }

        saveRank(rank);
        PermissionUtil.invalidateCache();
        refreshPlayersWithRankOrChild(rank.getName());
        return true;
    }

    public static boolean removePermission(String rankName, String permission) {
        Rank rank = getRank(rankName);
        if (rank == null) {
            return false;
        }
        String clean = PermissionUtil.normalizePermission(permission);
        if (clean.isEmpty()) {
            return false;
        }

        if (!rank.removePermissionDirect(clean)) {
            return false;
        }

        saveRank(rank);
        PermissionUtil.invalidateCache();
        refreshPlayersWithRankOrChild(rank.getName());
        return true;
    }

    public static boolean setPlayerRank(Player player, String rankName) {
        if (player == null || rankName == null) {
            return false;
        }
        Rank targetRank = getRank(rankName);
        if (targetRank == null) {
            return false;
        }

        String uuidKey = player.getUniqueId().toString();
        playersConfig.set("players." + uuidKey + ".rank", targetRank.getName());
        playersConfig.set("players." + uuidKey + ".last_name", player.getName());
        removeLegacyNameEntry(player.getName(), uuidKey);
        savePlayersFile();

        applyRank(player);
        return true;
    }

    public static boolean setPlayerRank(UUID uuid, String lastKnownName, String rankName) {
        if (uuid == null || rankName == null) {
            return false;
        }
        Rank targetRank = getRank(rankName);
        if (targetRank == null) {
            return false;
        }

        String uuidKey = uuid.toString();
        playersConfig.set("players." + uuidKey + ".rank", targetRank.getName());
        if (lastKnownName != null && !lastKnownName.isBlank()) {
            playersConfig.set("players." + uuidKey + ".last_name", lastKnownName);
            removeLegacyNameEntry(lastKnownName, uuidKey);
        }
        savePlayersFile();

        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            applyRank(online);
        }
        return true;
    }

    public static boolean setPlayerRank(String playerName, String rankName) {
        if (playerName == null || rankName == null) {
            return false;
        }
        Player online = Bukkit.getPlayerExact(playerName);
        if (online != null) {
            return setPlayerRank(online, rankName);
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(playerName);
        if (offline != null) {
            return setPlayerRank(offline.getUniqueId(), offline.getName(), rankName);
        }
        return false;
    }

    public static void applyRank(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }

        Rank rank = getPlayerRank(player);
        if (rank == null) {
            rank = getRank(DEFAULT_RANK);
        }
        if (rank == null) {
            return;
        }

        PermissionAttachment existing = attachments.get(player.getUniqueId());
        if (existing != null && existing.getPermissible() != player) {
            attachments.remove(player.getUniqueId());
            existing = null;
        }

        PermissionAttachment attachment = existing;
        if (attachment == null) {
            attachment = player.addAttachment(ParkCore.getInstance());
            attachments.put(player.getUniqueId(), attachment);
        } else {
            for (String perm : new ArrayList<>(attachment.getPermissions().keySet())) {
                attachment.unsetPermission(perm);
            }
        }

        for (String perm : getAllPermissions(rank)) {
            attachment.setPermission(perm, true);
        }

        player.recalculatePermissions();
        player.displayName(ComponentUtil.legacy(rank.getPrefix() + player.getName() + rank.getSuffix()));
    }

    public static void handleQuit(Player player) {
        if (player == null) {
            return;
        }
        PermissionAttachment attachment = attachments.remove(player.getUniqueId());
        if (attachment != null) {
            try {
                player.removeAttachment(attachment);
            } catch (IllegalArgumentException ignored) {
                // Attachment was already detached by server teardown
            }
        }
    }

    public static void saveRank(Rank rank) {
        writeRankSection(rank);
        saveRanksFile();
    }

    private static void writeRankSection(Rank rank) {
        String path = "ranks." + rank.getName();
        ranksConfig.set(path + ".display_name", ComponentUtil.toAmpersand(rank.getDisplayName()));
        ranksConfig.set(path + ".prefix", ComponentUtil.toAmpersand(rank.getPrefix()));
        ranksConfig.set(path + ".suffix", ComponentUtil.toAmpersand(rank.getSuffix()));
        ranksConfig.set(path + ".permissions", new ArrayList<>(rank.getPermissions()));
        ranksConfig.set(path + ".inheritance", new ArrayList<>(rank.getInheritance()));
    }

    public static void reloadRanks() {
        if (ranksFile == null || playersFile == null) {
            setup();
            return;
        }
        ranksConfig = YamlConfiguration.loadConfiguration(ranksFile);
        playersConfig = YamlConfiguration.loadConfiguration(playersFile);
        loadRanks();
        refreshAllOnlinePlayers();
    }

    public static void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            handleQuit(player);
        }
        attachments.clear();
        ranks.clear();
        PermissionUtil.invalidateCache();
    }

    private static void refreshPlayersWithRankOrChild(String changedRankName) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Rank playerRank = getPlayerRank(player);
            if (inheritsFrom(playerRank, changedRankName)) {
                applyRank(player);
            }
        }
    }

    private static void refreshAllOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            applyRank(player);
        }
    }

    private static void removeLegacyNameEntry(String playerName, String uuidKey) {
        if (playerName == null || playerName.equalsIgnoreCase(uuidKey)) {
            return;
        }
        ConfigurationSection playersSection = playersConfig.getConfigurationSection("players");
        if (playersSection == null) {
            return;
        }
        for (String key : new ArrayList<>(playersSection.getKeys(false))) {
            if (!key.equals(uuidKey) && key.equalsIgnoreCase(playerName)) {
                playersConfig.set("players." + key, null);
            }
        }
    }

    private static void saveRanksFile() {
        try {
            ranksConfig.save(ranksFile);
        } catch (IOException e) {
            ParkCore.getInstance().getLogger().log(Level.SEVERE, "Failed to save Ranks/ranks.yml", e);
        }
    }

    private static void savePlayersFile() {
        try {
            playersConfig.save(playersFile);
        } catch (IOException e) {
            ParkCore.getInstance().getLogger().log(Level.SEVERE, "Failed to save Ranks/players.yml", e);
        }
    }

    public static Rank getRank(String name) {
        if (name == null) {
            return null;
        }
        return ranks.get(name.toLowerCase(Locale.ROOT));
    }

    public static List<Rank> getAllRanks() {
        return new ArrayList<>(ranks.values());
    }

    public static Rank getPlayerRank(Player player) {
        if (player == null) {
            return getRank(DEFAULT_RANK);
        }
        String uuidKey = player.getUniqueId().toString();
        String rankName = playersConfig.getString("players." + uuidKey + ".rank");

        if (rankName == null) {
            // One-time migration from legacy username-keyed entries
            String legacyRank = findLegacyRankByName(player.getName(), uuidKey);
            if (legacyRank != null) {
                rankName = legacyRank;
                playersConfig.set("players." + uuidKey + ".rank", legacyRank.toLowerCase(Locale.ROOT));
                playersConfig.set("players." + uuidKey + ".last_name", player.getName());
                removeLegacyNameEntry(player.getName(), uuidKey);
                savePlayersFile();
            } else {
                rankName = DEFAULT_RANK;
            }
        }

        Rank resolved = getRank(rankName);
        return resolved != null ? resolved : getRank(DEFAULT_RANK);
    }

    private static String findLegacyRankByName(String playerName, String uuidKey) {
        ConfigurationSection playersSection = playersConfig.getConfigurationSection("players");
        if (playersSection == null || playerName == null) {
            return null;
        }
        for (String key : playersSection.getKeys(false)) {
            if (!key.equals(uuidKey) && key.equalsIgnoreCase(playerName)) {
                return playersConfig.getString("players." + key + ".rank");
            }
        }
        return null;
    }

    public static Rank getPlayerRank(UUID uuid) {
        if (uuid == null) {
            return getRank(DEFAULT_RANK);
        }
        String rankName = playersConfig.getString("players." + uuid + ".rank", DEFAULT_RANK);
        Rank resolved = getRank(rankName);
        return resolved != null ? resolved : getRank(DEFAULT_RANK);
    }
}
