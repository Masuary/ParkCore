package net.ndgwebdesign.parkCore.audio;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

public final class AudioRegionManager {

    private static final Map<String, AudioRegion> regions = new LinkedHashMap<>();
    private static final Map<String, List<AudioRegion>> regionsByWorld = new LinkedHashMap<>();
    private static File file;
    private static FileConfiguration config;

    private AudioRegionManager() {
    }

    public static void setup() {
        ParkCore plugin = ParkCore.getInstance();
        file = new File(plugin.getDataFolder(), "audio.yml");
        if (!file.exists()) {
            plugin.saveResource("audio.yml", false);
        }

        config = YamlConfiguration.loadConfiguration(file);
        if (config.getConfigurationSection("audio.regions") == null) {
            config.createSection("audio.regions");
            saveConfig();
        }
        loadRegions();
    }

    public static void reload() {
        if (file == null) {
            setup();
            return;
        }
        config = YamlConfiguration.loadConfiguration(file);
        if (config.getConfigurationSection("audio.regions") == null) {
            config.createSection("audio.regions");
        }
        loadRegions();
    }

    public static void shutdown() {
        regions.clear();
        regionsByWorld.clear();
        config = null;
        file = null;
    }

    public static boolean addRegion(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2,
            String audioUrl, boolean loop) {
        if (config == null) {
            setup();
        }
        if (!ComponentUtil.isValidKey(name) || world == null || world.isBlank()) {
            return false;
        }

        String key = name.toLowerCase(Locale.ROOT);
        int minX = Math.min(x1, x2);
        int minY = Math.min(y1, y2);
        int minZ = Math.min(z1, z2);
        int maxX = Math.max(x1, x2);
        int maxY = Math.max(y1, y2);
        int maxZ = Math.max(z1, z2);

        String path = "audio.regions." + key;
        config.set(path + ".world", world);
        config.set(path + ".min.x", minX);
        config.set(path + ".min.y", minY);
        config.set(path + ".min.z", minZ);
        config.set(path + ".max.x", maxX);
        config.set(path + ".max.y", maxY);
        config.set(path + ".max.z", maxZ);
        config.set(path + ".url", audioUrl);
        config.set(path + ".loop", loop);

        saveConfig();
        AudioRegion region = new AudioRegion(key, world, minX, minY, minZ, maxX, maxY, maxZ, audioUrl, loop);
        regions.put(key, region);
        rebuildWorldIndex();
        return true;
    }

    public static boolean deleteRegion(String name) {
        if (config == null) {
            setup();
        }
        if (name == null) {
            return false;
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (!regions.containsKey(key)) {
            return false;
        }

        regions.remove(key);
        ConfigurationSection section = config.getConfigurationSection("audio.regions");
        if (section != null) {
            for (String existingKey : new ArrayList<>(section.getKeys(false))) {
                if (existingKey.equalsIgnoreCase(key)) {
                    config.set("audio.regions." + existingKey, null);
                }
            }
        }
        saveConfig();
        rebuildWorldIndex();
        return true;
    }

    public static AudioRegion getRegion(String name) {
        if (name == null) {
            return null;
        }
        return regions.get(name.toLowerCase(Locale.ROOT));
    }

    public static List<AudioRegion> getAllRegions() {
        return Collections.unmodifiableList(new ArrayList<>(regions.values()));
    }

    public static AudioRegion findRegion(Location location) {
        if (location == null || location.getWorld() == null) {
            return null;
        }
        String worldKey = location.getWorld().getName().toLowerCase(Locale.ROOT);
        List<AudioRegion> worldRegions = regionsByWorld.get(worldKey);
        if (worldRegions == null || worldRegions.isEmpty()) {
            return null;
        }

        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();
        for (AudioRegion region : worldRegions) {
            if (region.contains(worldKey, x, y, z)) {
                return region;
            }
        }
        return null;
    }

    private static void loadRegions() {
        regions.clear();
        ConfigurationSection section = config.getConfigurationSection("audio.regions");
        if (section != null) {
            for (String rawKey : section.getKeys(false)) {
                String path = "audio.regions." + rawKey;
                String world = config.getString(path + ".world");
                if (world == null || world.isBlank()) {
                    continue;
                }

                String key = rawKey.toLowerCase(Locale.ROOT);
                int minX = config.getInt(path + ".min.x");
                int minY = config.getInt(path + ".min.y");
                int minZ = config.getInt(path + ".min.z");
                int maxX = config.getInt(path + ".max.x");
                int maxY = config.getInt(path + ".max.y");
                int maxZ = config.getInt(path + ".max.z");
                String url = config.getString(path + ".url", "");
                boolean loop = config.getBoolean(path + ".loop", true);

                regions.put(key, new AudioRegion(key, world, minX, minY, minZ, maxX, maxY, maxZ, url, loop));
            }
        }
        rebuildWorldIndex();
    }

    private static void rebuildWorldIndex() {
        regionsByWorld.clear();
        for (AudioRegion region : regions.values()) {
            String worldKey = region.getWorld().toLowerCase(Locale.ROOT);
            regionsByWorld.computeIfAbsent(worldKey, k -> new ArrayList<>()).add(region);
        }
    }

    private static void saveConfig() {
        try {
            config.save(file);
        } catch (IOException e) {
            ParkCore.getInstance().getLogger().log(Level.SEVERE, "Could not save audio.yml", e);
        }
    }
}
