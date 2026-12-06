package net.ndgwebdesign.parkCore.managers;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.objects.AttractionStatus;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;

public final class AttractionConfigManager {

    private static File file;
    private static FileConfiguration config;

    private AttractionConfigManager() {
    }

    public static void setup() {
        if (config != null) {
            return;
        }

        ParkCore plugin = ParkCore.getInstance();
        file = new File(plugin.getDataFolder(), "attractions.yml");
        if (!file.exists()) {
            plugin.saveResource("attractions.yml", false);
        }

        config = YamlConfiguration.loadConfiguration(file);
        if (config.getConfigurationSection("attractions.regions") == null) {
            config.createSection("attractions.regions");
            saveConfig();
        }
    }

    public static FileConfiguration getConfig() {
        if (config == null) {
            setup();
        }
        return config;
    }

    public static void saveConfig() {
        if (config == null) {
            setup();
        }
        try {
            config.save(file);
        } catch (IOException e) {
            ParkCore.getInstance().getLogger().log(Level.SEVERE, "Failed to save attractions.yml", e);
        }
    }

    public static void reloadConfig() {
        if (file == null) {
            setup();
            return;
        }
        config = YamlConfiguration.loadConfiguration(file);
        if (config.getConfigurationSection("attractions.regions") == null) {
            config.createSection("attractions.regions");
        }
    }

    public static void shutdown() {
        config = null;
        file = null;
    }

    public static List<String> getRegions() {
        setup();
        ConfigurationSection section = config.getConfigurationSection("attractions.regions");
        if (section == null) {
            return List.of();
        }
        return List.copyOf(section.getKeys(false));
    }

    public static String resolveRegionKey(String region) {
        setup();
        if (region == null) {
            return null;
        }
        ConfigurationSection section = config.getConfigurationSection("attractions.regions");
        if (section == null) {
            return null;
        }
        for (String key : section.getKeys(false)) {
            if (key.equalsIgnoreCase(region)) {
                return key;
            }
        }
        return null;
    }

    public static String resolveAttractionKey(String regionKey, String name) {
        setup();
        if (regionKey == null || name == null) {
            return null;
        }
        ConfigurationSection section = config.getConfigurationSection("attractions.regions." + regionKey);
        if (section == null) {
            return null;
        }
        for (String key : section.getKeys(false)) {
            if (key.equalsIgnoreCase(name)) {
                return key;
            }
        }
        return null;
    }

    public static void addAttraction(String region, String name, AttractionStatus status, Location loc) {
        setup();
        String existingRegion = resolveRegionKey(region);
        String regionKey = existingRegion != null ? existingRegion : region;
        String existingName = resolveAttractionKey(regionKey, name);
        String attractionKey = existingName != null ? existingName : name;

        String path = "attractions.regions." + regionKey + "." + attractionKey;
        config.set(path + ".status", (status == null ? AttractionStatus.CLOSED : status).name());

        if (loc != null && loc.getWorld() != null) {
            config.set(path + ".location.world", loc.getWorld().getName());
            config.set(path + ".location.x", loc.getX());
            config.set(path + ".location.y", loc.getY());
            config.set(path + ".location.z", loc.getZ());
        }

        saveConfig();
    }

    public static void saveSigns(String region, String name, Collection<Attraction.SignPosition> signs) {
        setup();
        String regionKey = resolveRegionKey(region);
        if (regionKey == null) {
            return;
        }
        String attractionKey = resolveAttractionKey(regionKey, name);
        if (attractionKey == null) {
            return;
        }

        String path = "attractions.regions." + regionKey + "." + attractionKey + ".signs";
        List<String> serialized = new ArrayList<>();
        for (Attraction.SignPosition sign : signs) {
            serialized.add(sign.world() + "," + sign.x() + "," + sign.y() + "," + sign.z());
        }
        config.set(path, serialized);
        saveConfig();
    }

    public static List<Attraction.SignPosition> getSigns(String region, String name) {
        setup();
        String path = "attractions.regions." + region + "." + name + ".signs";
        List<String> raw = config.getStringList(path);
        List<Attraction.SignPosition> result = new ArrayList<>();
        for (String entry : raw) {
            String[] parts = entry.split(",");
            if (parts.length != 4) {
                continue;
            }
            try {
                result.add(new Attraction.SignPosition(
                        parts[0],
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[3])
                ));
            } catch (NumberFormatException ignored) {
                ParkCore.getInstance().getLogger().warning("Ignoring malformed sign entry '" + entry + "' for attraction " + name);
            }
        }
        return result;
    }

    public static boolean regionExists(String region) {
        return resolveRegionKey(region) != null;
    }

    public static List<String> getAttractions(String region) {
        setup();
        String regionKey = resolveRegionKey(region);
        if (regionKey == null) {
            return List.of();
        }
        ConfigurationSection section = config.getConfigurationSection("attractions.regions." + regionKey);
        if (section == null) {
            return List.of();
        }
        return List.copyOf(section.getKeys(false));
    }

    public static AttractionStatus getStatus(String region, String name) {
        setup();
        String path = "attractions.regions." + region + "." + name + ".status";
        String val = config.getString(path, "CLOSED");
        if (val == null || val.isBlank()) {
            return AttractionStatus.CLOSED;
        }
        try {
            return AttractionStatus.valueOf(val.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            ParkCore.getInstance().getLogger().warning("Invalid attraction status '" + val + "' for " + name + "; defaulting to CLOSED.");
            return AttractionStatus.CLOSED;
        }
    }

    public static Location getLocation(String region, String name) {
        setup();
        String base = "attractions.regions." + region + "." + name + ".location";
        if (!config.contains(base)) {
            return null;
        }

        String worldName = config.getString(base + ".world");
        if (worldName == null || worldName.isBlank()) {
            return null;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            ParkCore.getInstance().getLogger().warning("World '" + worldName + "' is not loaded for attraction " + name);
            return null;
        }

        double x = config.getDouble(base + ".x");
        double y = config.getDouble(base + ".y");
        double z = config.getDouble(base + ".z");
        return new Location(world, x, y, z);
    }

    public static boolean removeAttraction(String region, String name) {
        setup();
        String regionKey = resolveRegionKey(region);
        if (regionKey == null) {
            return false;
        }
        String attractionKey = resolveAttractionKey(regionKey, name);
        if (attractionKey == null) {
            return false;
        }

        String path = "attractions.regions." + regionKey + "." + attractionKey;
        config.set(path, null);

        ConfigurationSection regionSection = config.getConfigurationSection("attractions.regions." + regionKey);
        if (regionSection == null || regionSection.getKeys(false).isEmpty()) {
            config.set("attractions.regions." + regionKey, null);
        }

        saveConfig();
        return true;
    }
}
