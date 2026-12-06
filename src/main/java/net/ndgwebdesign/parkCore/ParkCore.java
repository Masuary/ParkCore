package net.ndgwebdesign.parkCore;

import net.ndgwebdesign.parkCore.api.ApiServer;
import net.ndgwebdesign.parkCore.audio.AudioManager;
import net.ndgwebdesign.parkCore.audio.AudioRegionManager;
import net.ndgwebdesign.parkCore.commands.GamemodeCommand;
import net.ndgwebdesign.parkCore.commands.ParkCoreCommand;
import net.ndgwebdesign.parkCore.commands.WarpCommand;
import net.ndgwebdesign.parkCore.commands.sub.AudioCommand;
import net.ndgwebdesign.parkCore.commands.tab.ParkCoreTabCompleter;
import net.ndgwebdesign.parkCore.commands.tab.WarpTabCompleter;
import net.ndgwebdesign.parkCore.listeners.AdminMenuListener;
import net.ndgwebdesign.parkCore.listeners.AttractionMenuClickListener;
import net.ndgwebdesign.parkCore.listeners.AttractionSignCreateListener;
import net.ndgwebdesign.parkCore.listeners.AudioRegionListener;
import net.ndgwebdesign.parkCore.listeners.MenuClickListener;
import net.ndgwebdesign.parkCore.listeners.MenuItemListener;
import net.ndgwebdesign.parkCore.listeners.PermissionSearchListener;
import net.ndgwebdesign.parkCore.listeners.PlayerJoinListener;
import net.ndgwebdesign.parkCore.listeners.PlayerJoinRankListener;
import net.ndgwebdesign.parkCore.listeners.PlayerQuitListener;
import net.ndgwebdesign.parkCore.listeners.PlayerSelectMenuListener;
import net.ndgwebdesign.parkCore.listeners.PluginFilterMenuListener;
import net.ndgwebdesign.parkCore.listeners.RankMenuListener;
import net.ndgwebdesign.parkCore.listeners.RankPermissionMenuListener;
import net.ndgwebdesign.parkCore.listeners.RankPermissionSelectListener;
import net.ndgwebdesign.parkCore.listeners.RidePanelChatListener;
import net.ndgwebdesign.parkCore.managers.AttractionConfigManager;
import net.ndgwebdesign.parkCore.managers.AttractionManager;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.managers.RidePanelConfirmationManager;
import net.ndgwebdesign.parkCore.managers.WarpManager;
import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.rides.RideOperateHook;
import net.ndgwebdesign.parkCore.utils.PermissionSearchSession;
import net.ndgwebdesign.parkCore.utils.PermissionUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class ParkCore extends JavaPlugin {

    private static ParkCore instance;

    private FileConfiguration menuConfig;
    private ApiServer apiServer;
    private AudioCommand audioCommand;
    private RideOperateHook rideOperateHook;

    @Override
    public void onEnable() {
        instance = this;
        printStartupBanner();

        saveDefaultConfig();
        loadMenuConfig();

        AttractionConfigManager.setup();
        WarpManager.setup();
        RankManager.setup();
        AudioRegionManager.setup();

        loadAttractions();
        refreshRideOperateHook();

        registerCommands();
        registerListeners();

        startApiServerIfEnabled();

        // Apply ranks for players already online (e.g., after /reload)
        for (Player player : Bukkit.getOnlinePlayers()) {
            RankManager.applyRank(player);
        }

        getLogger().info("Successfully enabled ParkCore " + getPluginMeta().getVersion() + ".");
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabling ParkCore...");

        stopApiServer();
        Bukkit.getScheduler().cancelTasks(this);

        RankManager.shutdown();
        AudioCommand.shutdown();
        AudioManager.shutdown();
        AudioRegionManager.shutdown();
        AttractionManager.clear();
        AttractionConfigManager.shutdown();
        WarpManager.shutdown();
        PermissionSearchSession.clearAll();
        RidePanelConfirmationManager.clearAll();
        PermissionUtil.invalidateCache();

        instance = null;
        getLogger().info("Successfully disabled ParkCore.");
    }

    public void reloadAll() {
        reloadConfig();
        loadMenuConfig();

        AttractionConfigManager.reloadConfig();
        loadAttractions();
        WarpManager.reload();
        AudioRegionManager.reload();
        RankManager.reloadRanks();
        PermissionUtil.invalidateCache();
        refreshRideOperateHook();

        stopApiServer();
        startApiServerIfEnabled();
    }

    private void loadMenuConfig() {
        File menuFile = new File(getDataFolder(), "Menu/menu.yml");
        if (!menuFile.exists()) {
            saveResource("Menu/menu.yml", false);
        }
        menuConfig = YamlConfiguration.loadConfiguration(menuFile);
    }

    private void registerCommands() {
        audioCommand = new AudioCommand();
        GamemodeCommand gamemodeCommand = new GamemodeCommand();

        PluginCommand parkCoreCmd = getCommand("parkcore");
        if (parkCoreCmd != null) {
            parkCoreCmd.setExecutor(new ParkCoreCommand(audioCommand));
            parkCoreCmd.setTabCompleter(new ParkCoreTabCompleter());
        }

        PluginCommand warpCmd = getCommand("warp");
        if (warpCmd != null) {
            warpCmd.setExecutor(new WarpCommand());
            warpCmd.setTabCompleter(new WarpTabCompleter());
        }

        PluginCommand audioCmd = getCommand("audio");
        if (audioCmd != null) {
            audioCmd.setExecutor(audioCommand);
        }

        for (String gmName : new String[]{"gmc", "gms", "gma", "gmsp"}) {
            PluginCommand gmCmd = getCommand(gmName);
            if (gmCmd != null) {
                gmCmd.setExecutor(gamemodeCommand);
            }
        }
    }

    private void registerListeners() {
        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new RidePanelChatListener(), this);
        pm.registerEvents(new PlayerJoinListener(), this);
        pm.registerEvents(new PlayerQuitListener(), this);
        pm.registerEvents(new MenuItemListener(), this);
        pm.registerEvents(new MenuClickListener(), this);
        pm.registerEvents(new AttractionMenuClickListener(), this);
        pm.registerEvents(new AttractionSignCreateListener(), this);
        pm.registerEvents(new AudioRegionListener(), this);

        pm.registerEvents(new PlayerJoinRankListener(), this);
        pm.registerEvents(new RankMenuListener(), this);
        pm.registerEvents(new PlayerSelectMenuListener(), this);
        pm.registerEvents(new AdminMenuListener(), this);
        pm.registerEvents(new RankPermissionSelectListener(), this);
        pm.registerEvents(new RankPermissionMenuListener(), this);
        pm.registerEvents(new PluginFilterMenuListener(), this);
        pm.registerEvents(new PermissionSearchListener(), this);
    }

    private void loadAttractions() {
        AttractionManager.clear();
        for (String region : AttractionConfigManager.getRegions()) {
            for (String name : AttractionConfigManager.getAttractions(region)) {
                Attraction attraction = new Attraction(name, region);
                attraction.setStatusWithoutSignUpdate(AttractionConfigManager.getStatus(region, name));
                attraction.setLocation(AttractionConfigManager.getLocation(region, name));
                for (Attraction.SignPosition signPos : AttractionConfigManager.getSigns(region, name)) {
                    attraction.addSign(signPos);
                }
                AttractionManager.addAttraction(attraction);
            }
        }
    }

    private void startApiServerIfEnabled() {
        if (!getConfig().getBoolean("api.enabled", false)) {
            return;
        }
        String host = getConfig().getString("api.host", "127.0.0.1");
        int port = getConfig().getInt("api.port", 8080);
        String key = getConfig().getString("api.key", "");
        int maxConnections = getConfig().getInt("api.max_connections", 16);
        int timeoutMs = getConfig().getInt("api.socket_timeout_ms", 5000);

        ApiServer server = new ApiServer(this, host, port, key, maxConnections, timeoutMs);
        if (server.start()) {
            apiServer = server;
        }
    }

    private void stopApiServer() {
        if (apiServer != null) {
            apiServer.stop();
            apiServer = null;
        }
    }

    private void refreshRideOperateHook() {
        if (Bukkit.getPluginManager().isPluginEnabled("RideOperate")) {
            rideOperateHook = new RideOperateHook();
        } else {
            rideOperateHook = null;
        }
    }

    private void printStartupBanner() {
        getLogger().info("ParkCore - Themepark Management Plugin");
        getLogger().info("Version: " + getPluginMeta().getVersion());
        getLogger().info("Authors: " + String.join(", ", getPluginMeta().getAuthors()));
    }

    public static ParkCore getInstance() {
        return instance;
    }

    public RideOperateHook getRideOperateHook() {
        if (rideOperateHook == null && Bukkit.getPluginManager().isPluginEnabled("RideOperate")) {
            rideOperateHook = new RideOperateHook();
        }
        return rideOperateHook;
    }

    public FileConfiguration getMenuConfig() {
        return menuConfig;
    }
}
