package net.ndgwebdesign.parkCore.managers;

import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.objects.Warp;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

public final class WarpManager {

    private static final Map<String, Warp> warps = new LinkedHashMap<>();
    private static File file;
    private static FileConfiguration config;

    private WarpManager() {
    }

    public static void setup() {
        ParkCore plugin = ParkCore.getInstance();
        file = new File(plugin.getDataFolder(), "warps.yml");
        if (!file.exists()) {
            plugin.saveResource("warps.yml", false);
        }

        config = YamlConfiguration.loadConfiguration(file);
        loadWarps();
    }

    public static void reload() {
        if (file == null) {
            setup();
            return;
        }
        config = YamlConfiguration.loadConfiguration(file);
        loadWarps();
    }

    public static void shutdown() {
        warps.clear();
        config = null;
        file = null;
    }

    public static void loadWarps() {
        warps.clear();
        if (config == null) {
            return;
        }

        ConfigurationSection section = config.getConfigurationSection("warps");
        if (section == null) {
            return;
        }

        for (String name : section.getKeys(false)) {
            String base = "warps." + name;
            String worldName = config.getString(base + ".world");
            if (worldName == null || worldName.isBlank()) {
                ParkCore.getInstance().getLogger().warning("Skipping warp '" + name + "' with missing world.");
                continue;
            }
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                ParkCore.getInstance().getLogger().warning("Skipping warp '" + name + "': world '" + worldName + "' is not loaded.");
                continue;
            }

            Location loc = new Location(
                    world,
                    config.getDouble(base + ".x"),
                    config.getDouble(base + ".y"),
                    config.getDouble(base + ".z"),
                    (float) config.getDouble(base + ".yaw"),
                    (float) config.getDouble(base + ".pitch")
            );
            warps.put(name.toLowerCase(Locale.ROOT), new Warp(name, loc));
        }
    }

    public static boolean createWarp(String name, Location location) {
        if (!ComponentUtil.isValidKey(name) || location == null || location.getWorld() == null) {
            return false;
        }
        if (exists(name)) {
            return false;
        }
        saveWarp(new Warp(name, location));
        return true;
    }

    public static void saveWarp(Warp warp) {
        if (config == null) {
            setup();
        }
        Location loc = warp.getLocation();
        if (loc == null || loc.getWorld() == null) {
            return;
        }

        String base = "warps." + warp.getName();
        config.set(base + ".world", loc.getWorld().getName());
        config.set(base + ".x", loc.getX());
        config.set(base + ".y", loc.getY());
        config.set(base + ".z", loc.getZ());
        config.set(base + ".yaw", loc.getYaw());
        config.set(base + ".pitch", loc.getPitch());

        saveFile();
        warps.put(warp.getName().toLowerCase(Locale.ROOT), warp);
    }

    public static boolean deleteWarp(String name) {
        if (config == null) {
            setup();
        }
        if (name == null) {
            return false;
        }

        String lower = name.toLowerCase(Locale.ROOT);
        Warp removed = warps.remove(lower);

        ConfigurationSection section = config.getConfigurationSection("warps");
        boolean removedFromConfig = false;
        if (section != null) {
            for (String key : new ArrayList<>(section.getKeys(false))) {
                if (key.equalsIgnoreCase(name)) {
                    config.set("warps." + key, null);
                    removedFromConfig = true;
                }
            }
        }

        if (removed != null || removedFromConfig) {
            saveFile();
            return true;
        }
        return false;
    }

    public static void removeWarp(String name) {
        deleteWarp(name);
    }

    private static void saveFile() {
        try {
            config.save(file);
        } catch (IOException e) {
            ParkCore.getInstance().getLogger().log(Level.SEVERE, "Failed to save warps.yml", e);
        }
    }

    public static boolean exists(String name) {
        return name != null && warps.containsKey(name.toLowerCase(Locale.ROOT));
    }

    public static Warp getWarp(String name) {
        return name == null ? null : warps.get(name.toLowerCase(Locale.ROOT));
    }

    public static Collection<Warp> getAllWarps() {
        return Collections.unmodifiableCollection(warps.values());
    }

    public static int getWarpCount() {
        return warps.size();
    }
}
