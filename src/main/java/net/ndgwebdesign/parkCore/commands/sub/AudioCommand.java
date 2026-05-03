package net.ndgwebdesign.parkCore.commands.sub;

import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.bukkit.WorldEditPlugin;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.LocalSession;
import net.ndgwebdesign.parkCore.audio.AudioManager;
import net.ndgwebdesign.parkCore.audio.AudioRegionManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.ndgwebdesign.parkCore.ParkCore;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AudioCommand {

    private static final Map<String, Location> pos1 = new HashMap<>();
    private static final Map<String, Location> pos2 = new HashMap<>();
    private static final Map<UUID, PreviousRegionInfo> previousRegionInfo = new ConcurrentHashMap<>();

    public boolean handle(CommandSender sender, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cPlayers only.");
            return true;
        }

        // /parkcore audio
        if (args.length == 1) {
            String token = AudioManager.getToken(player.getUniqueId());
            String url = AudioManager.getWebBaseUrl() + "?token=" + token;

            player.sendMessage(Component.text("Click to connect your audio:").color(NamedTextColor.GREEN));
            player.sendMessage(
                    Component.text(url)
                            .color(NamedTextColor.YELLOW)
                            .clickEvent(ClickEvent.openUrl(url)));
            return true;
        }

        if (args[1].equalsIgnoreCase("region")) {
            return handleRegion(player, args);
        }

        if (args[1].equalsIgnoreCase("playregion")) {
            return handlePlayRegion(player, args);
        }

        // /parkcore audio play <url>
        if (args[1].equalsIgnoreCase("play")) {

            if (args.length < 3) {
                player.sendMessage("§cUsage: /parkcore audio play <url>");
                return true;
            }

            String audioUrl = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length)).trim();

            if (!AudioManager.isAllowedAudioUrl(audioUrl)) {
                player.sendMessage("§cOnly direct audio files (.mp3/.ogg/.wav) or YouTube links are allowed.");
                return true;
            }

            AudioManager.sendPlayToSiteAsync(player.getUniqueId(), audioUrl)
                    .whenComplete((sent, error) -> Bukkit.getScheduler().runTask(ParkCore.getInstance(), () -> {
                        if (error != null || !Boolean.TRUE.equals(sent)) {
                            player.sendMessage("§cFailed to send audio.");
                            return;
                        }

                        player.sendMessage("§aAudio sent!");
                    }));

            return true;
        }

        return true;
    }

    private boolean handleRegion(Player player, String[] args) {
        if (!player.hasPermission("parkcore.audio.admin")) {
            player.sendMessage("§cYou do not have permission to manage audio regions.");
            return true;
        }

        AudioRegionManager.setup();

        if (args.length < 3) {
            player.sendMessage("§cUsage: /parkcore audio region <pos1|pos2|create|worldedit|delete|list>");
            return true;
        }

        String playerKey = player.getName().toLowerCase();

        // Set position 1
        if (args[2].equalsIgnoreCase("pos1")) {
            pos1.put(playerKey, player.getLocation());
            player.sendMessage("§aPosition 1 set at §e" + player.getLocation().getBlockX() + ", "
                    + player.getLocation().getBlockY() + ", " + player.getLocation().getBlockZ());
            return true;
        }

        // Set position 2
        if (args[2].equalsIgnoreCase("pos2")) {
            pos2.put(playerKey, player.getLocation());
            player.sendMessage("§aPosition 2 set at §e" + player.getLocation().getBlockX() + ", "
                    + player.getLocation().getBlockY() + ", " + player.getLocation().getBlockZ());
            return true;
        }

        // List regions
        if (args[2].equalsIgnoreCase("list")) {
            var names = AudioRegionManager.getRegionNames();
            player.sendMessage("§eAudio regions: §f" + (names.isEmpty() ? "none" : String.join(", ", names)));
            return true;
        }

        // Delete region
        if (args[2].equalsIgnoreCase("delete")) {
            if (args.length < 4) {
                player.sendMessage("§cUsage: /parkcore audio region delete <name>");
                return true;
            }

            boolean deleted = AudioRegionManager.deleteRegion(args[3]);
            player.sendMessage(deleted
                    ? "§aAudio region removed: §e" + args[3]
                    : "§cAudio region not found: §e" + args[3]);
            return true;
        }

        // Create region from pos1/pos2 or WorldEdit selection.
        if (args[2].equalsIgnoreCase("create")) {
            if (args.length < 4) {
                player.sendMessage("§cUsage: /parkcore audio region create <name> [url] [loop:true|false]");
                return true;
            }

            String name = args[3].toLowerCase();
            ParsedRegionAudioInput parsed = null;
            if (args.length > 4) {
                parsed = parseRegionAudioInput(args, 4);
                if (parsed == null) {
                    player.sendMessage("§cUsage: /parkcore audio region create <name> [url] [loop:true|false]");
                    return true;
                }

                if (!AudioManager.isAllowedAudioUrl(parsed.audioUrl)) {
                    player.sendMessage("§cOnly direct audio files (.mp3/.ogg/.wav) or YouTube links are allowed.");
                    return true;
                }
            }

            // Try WorldEdit selection first (if installed and selection present)
            var plugin = Bukkit.getPluginManager().getPlugin("WorldEdit");
            if (plugin instanceof WorldEditPlugin worldEditPlugin) {
                try {
                    LocalSession session = worldEditPlugin.getSession(player);
                    Region selection = session.getSelection(BukkitAdapter.adapt(player.getWorld()));
                    BlockVector3 min = selection.getMinimumPoint();
                    BlockVector3 max = selection.getMaximumPoint();

                    String audioUrl = parsed == null ? null : parsed.audioUrl;
                    boolean loop = parsed != null && parsed.loop;

                    return createRegionAndConfirm(
                            player,
                            name,
                            player.getWorld().getName(),
                            min.getBlockX(), min.getBlockY(), min.getBlockZ(),
                            max.getBlockX(), max.getBlockY(), max.getBlockZ(),
                            audioUrl,
                            loop,
                            false);
                } catch (IncompleteRegionException ignored) {
                    // fall back to pos1/pos2
                } catch (Exception e) {
                    // fall back to pos1/pos2
                }
            }

            Location p1 = pos1.get(playerKey);
            Location p2 = pos2.get(playerKey);

            if (p1 == null || p2 == null) {
                player.sendMessage(
                        "§cYou must set pos1 and pos2 first using /parkcore audio region pos1 and pos2, or make a WorldEdit selection.");
                return true;
            }

            if (p1.getWorld() == null || p2.getWorld() == null || !p1.getWorld().equals(p2.getWorld())) {
                player.sendMessage("§cpos1 and pos2 must be in the same world.");
                return true;
            }

            int minX = Math.min(p1.getBlockX(), p2.getBlockX());
            int maxX = Math.max(p1.getBlockX(), p2.getBlockX());
            int minY = Math.min(p1.getBlockY(), p2.getBlockY());
            int maxY = Math.max(p1.getBlockY(), p2.getBlockY());
            int minZ = Math.min(p1.getBlockZ(), p2.getBlockZ());
            int maxZ = Math.max(p1.getBlockZ(), p2.getBlockZ());

            String audioUrl = parsed == null ? null : parsed.audioUrl;
            boolean loop = parsed != null && parsed.loop;

            return createRegionAndConfirm(
                    player,
                    name,
                    p1.getWorld().getName(),
                    minX, minY, minZ,
                    maxX, maxY, maxZ,
                    audioUrl,
                    loop,
                    true);
        }

        // Create region from WorldEdit selection
        if (args[2].equalsIgnoreCase("worldedit") || args[2].equalsIgnoreCase("we")) {
            if (args.length < 5) {
                player.sendMessage("§cUsage: /parkcore audio region worldedit <name> <url> [loop:true|false]");
                return true;
            }

            var plugin = Bukkit.getPluginManager().getPlugin("WorldEdit");
            if (!(plugin instanceof WorldEditPlugin worldEditPlugin)) {
                player.sendMessage("§cWorldEdit is not installed on this server.");
                return true;
            }

            ParsedRegionAudioInput parsed = parseRegionAudioInput(args, 4);
            if (parsed == null) {
                player.sendMessage("§cUsage: /parkcore audio region worldedit <name> <url> [loop:true|false]");
                return true;
            }

            if (!AudioManager.isAllowedAudioUrl(parsed.audioUrl)) {
                player.sendMessage("§cOnly direct audio files (.mp3/.ogg/.wav) or YouTube links are allowed.");
                return true;
            }

            try {
                LocalSession session = worldEditPlugin.getSession(player);
                Region selection = session.getSelection(BukkitAdapter.adapt(player.getWorld()));
                BlockVector3 min = selection.getMinimumPoint();
                BlockVector3 max = selection.getMaximumPoint();

                return createRegionAndConfirm(
                        player,
                        args[3].toLowerCase(),
                        player.getWorld().getName(),
                        min.getBlockX(), min.getBlockY(), min.getBlockZ(),
                        max.getBlockX(), max.getBlockY(), max.getBlockZ(),
                        parsed.audioUrl,
                        parsed.loop,
                        false);
            } catch (IncompleteRegionException e) {
                player.sendMessage("§cYour WorldEdit selection is incomplete. Set both corners first.");
                return true;
            } catch (Exception e) {
                player.sendMessage("§cCould not read your WorldEdit selection.");
                return true;
            }
        }

        player.sendMessage("§cUsage: /parkcore audio region <pos1|pos2|create|worldedit|delete|list>");
        return true;
    }

    private boolean createRegionAndConfirm(
            Player player,
            String name,
            String world,
            int minX, int minY, int minZ,
            int maxX, int maxY, int maxZ,
            String audioUrl,
            boolean loop,
            boolean clearManualPositions) {
        boolean created = AudioRegionManager.createRegion(
                name,
                world,
                minX, minY, minZ,
                maxX, maxY, maxZ,
                audioUrl,
                loop);

        if (!created) {
            player.sendMessage("§cAudio region already exists: §e" + name);
            return true;
        }

        if (clearManualPositions) {
            String playerKey = player.getName().toLowerCase();
            pos1.remove(playerKey);
            pos2.remove(playerKey);
        }

        player.sendMessage("§aAudio region created: §e" + name + " §7(loop=" + loop + ")");
        return true;
    }

    private ParsedRegionAudioInput parseRegionAudioInput(String[] args, int startIndex) {
        if (args.length <= startIndex) {
            return null;
        }

        boolean loop = false;
        int urlEnd = args.length;

        String maybeLoop = args[args.length - 1].toLowerCase();
        if (maybeLoop.equals("true") || maybeLoop.equals("false")) {
            loop = Boolean.parseBoolean(maybeLoop);
            urlEnd = args.length - 1;
        }

        String audioUrl = String.join(" ", Arrays.copyOfRange(args, startIndex, urlEnd)).trim();
        if (audioUrl.isBlank()) {
            return null;
        }

        return new ParsedRegionAudioInput(audioUrl, loop);
    }

    private record ParsedRegionAudioInput(String audioUrl, boolean loop) {
    }

    private record PreviousRegionInfo(String regionName, String audioUrl, boolean loop) {
    }

    private boolean handlePlayRegion(Player player, String[] args) {
        if (!player.hasPermission("parkcore.audio.admin")) {
            player.sendMessage("§cYou do not have permission to manage audio regions.");
            return true;
        }
        if (args.length < 4) {
            player.sendMessage("§cUsage: /parkcore audio playregion <name> <url>");
            return true;
        }

        String regionName = args[2].toLowerCase();
        String audioUrl = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length)).trim();

        if (!AudioManager.isAllowedAudioUrl(audioUrl)) {
            player.sendMessage("§cOnly direct audio files (.mp3/.ogg/.wav) or YouTube links are allowed.");
            return true;
        }

        var region = AudioRegionManager.getRegion(regionName);
        if (region == null) {
            player.sendMessage("§cAudio region not found: §e" + regionName);
            return true;
        }

        int matched = 0;
        int restoreSeconds = ParkCore.getInstance().getConfig().getInt("audio.playregion_restore_seconds", 180);

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getWorld() == null) {
                continue;
            }

            if (!region.contains(
                    online.getWorld().getName(),
                    online.getLocation().getBlockX(),
                    online.getLocation().getBlockY(),
                    online.getLocation().getBlockZ())) {
                continue;
            }

            UUID puid = online.getUniqueId();

            // Save previous region info so we can restore later
            String prevRegionName = AudioManager.getActiveRegion(puid);
            String prevUrl = null;
            boolean prevLoop = false;
            if (prevRegionName != null) {
                var prevRegion = AudioRegionManager.getRegion(prevRegionName);
                if (prevRegion != null) {
                    prevUrl = prevRegion.audioUrl;
                    prevLoop = prevRegion.loop;
                }
            }

            previousRegionInfo.put(puid, new PreviousRegionInfo(prevRegionName, prevUrl, prevLoop));

            AudioManager.setActiveRegion(puid, region.name);
            AudioManager.sendPlayToSiteAsync(puid, audioUrl, false);

            // Schedule restore after configured seconds (best-effort)
            Bukkit.getScheduler().runTaskLater(ParkCore.getInstance(), () -> {
                if (!online.isOnline()) {
                    previousRegionInfo.remove(puid);
                    return;
                }

                // Only restore if the player's active region is still this temporary region
                String currentActive = AudioManager.getActiveRegion(puid);
                if (currentActive == null || !currentActive.equalsIgnoreCase(region.name)) {
                    previousRegionInfo.remove(puid);
                    return;
                }

                PreviousRegionInfo info = previousRegionInfo.remove(puid);
                if (info == null || info.audioUrl == null || info.audioUrl.isBlank()) {
                    AudioManager.clearActiveRegion(puid);
                    AudioManager.stopPlayAtSiteAsync(puid);
                    return;
                }

                AudioManager.setActiveRegion(puid, info.regionName == null ? region.name : info.regionName);
                AudioManager.sendPlayToSiteAsync(puid, info.audioUrl, info.loop);
            }, restoreSeconds * 20L);

            matched++;
        }

        player.sendMessage("§aPlaying temporary audio in region §e" + regionName + "§a. Players in region: §e" + matched
                + "§a. Restores after " + restoreSeconds + "s.");
        return true;
    }
}