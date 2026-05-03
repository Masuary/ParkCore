package net.ndgwebdesign.parkCore.audio;

import net.ndgwebdesign.parkCore.ParkCore;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AudioRegionManager {

    private static final Map<String, AudioRegion> regions = new LinkedHashMap<>();
    private static File file;
    private static FileConfiguration config;

    public static void setup() {
        if (config != null) {
            return;
        }

        file = new File(ParkCore.getInstance().getDataFolder(), "audio.yml");
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                ParkCore.getInstance().getLogger().warning("Could not create audio.yml: " + e.getMessage());
            }
        }

        config = YamlConfiguration.loadConfiguration(file);

        if (config.getConfigurationSection("audio") == null) {
            config.createSection("audio");
        }
        if (config.getConfigurationSection("audio.regions") == null) {
            config.createSection("audio.regions");
        }

        saveConfig();
        loadRegions();
    }

    public static void reload() {
        setup();
        config = YamlConfiguration.loadConfiguration(file);
        loadRegions();
    }

    public static List<String> getRegionNames() {
        setup();
        return new ArrayList<>(regions.keySet());
    }

    public static AudioRegion getRegion(String name) {
        setup();
        if (name == null) {
            return null;
        }
        return regions.get(name.toLowerCase());
    }

    public static boolean createRegion(String name, String world, int minX, int minY, int minZ, int maxX, int maxY,
            int maxZ, String audioUrl, boolean loop) {
        setup();

        String key = name.toLowerCase();
        if (regions.containsKey(key)) {
            return false;
        }

        String base = "audio.regions." + key;
        config.set(base + ".world", world);
        config.set(base + ".min.x", minX);
        config.set(base + ".min.y", minY);
        config.set(base + ".min.z", minZ);
        config.set(base + ".max.x", maxX);
        config.set(base + ".max.y", maxY);
        config.set(base + ".max.z", maxZ);
        config.set(base + ".url", audioUrl);
        config.set(base + ".loop", loop);

        saveConfig();
        loadRegions();
        return true;
    }

    public static boolean updateRegionAudio(String name, String audioUrl, Boolean loop) {
        setup();

        String key = name.toLowerCase();
        if (!regions.containsKey(key)) {
            return false;
        }

        String base = "audio.regions." + key;
        config.set(base + ".url", audioUrl);

        if (loop != null) {
            config.set(base + ".loop", loop);
        }

        saveConfig();
        loadRegions();
        return true;
    }

    public static boolean deleteRegion(String name) {
        setup();

        String key = name.toLowerCase();
        if (!regions.containsKey(key)) {
            return false;
        }

        config.set("audio.regions." + key, null);
        saveConfig();
        loadRegions();
        return true;
    }

    public static AudioRegion findRegion(Location location) {
        setup();

        if (location.getWorld() == null) {
            return null;
        }

        String worldName = location.getWorld().getName();
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();

        for (AudioRegion region : regions.values()) {
            if (region.contains(worldName, x, y, z)) {
                return region;
            }
        }

        return null;
    }

    private static void loadRegions() {
        regions.clear();

        ConfigurationSection section = config.getConfigurationSection("audio.regions");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            String base = "audio.regions." + key;

            String world = config.getString(base + ".world");
            String url = config.getString(base + ".url");
            boolean loop = config.getBoolean(base + ".loop", false);

            if (world == null || url == null || url.isBlank()) {
                continue;
            }

            int minX = config.getInt(base + ".min.x");
            int minY = config.getInt(base + ".min.y");
            int minZ = config.getInt(base + ".min.z");
            int maxX = config.getInt(base + ".max.x");
            int maxY = config.getInt(base + ".max.y");
            int maxZ = config.getInt(base + ".max.z");

            regions.put(key.toLowerCase(), new AudioRegion(
                    key.toLowerCase(),
                    world,
                    Math.min(minX, maxX),
                    Math.min(minY, maxY),
                    Math.min(minZ, maxZ),
                    Math.max(minX, maxX),
                    Math.max(minY, maxY),
                    Math.max(minZ, maxZ),
                    url,
                    loop));
        }
    }

    private static void saveConfig() {
        try {
            config.save(file);
        } catch (IOException e) {
            ParkCore.getInstance().getLogger().warning("Could not save audio.yml: " + e.getMessage());
        }
    }
}
