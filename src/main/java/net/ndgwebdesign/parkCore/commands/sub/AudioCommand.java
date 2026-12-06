package net.ndgwebdesign.parkCore.commands.sub;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.ndgwebdesign.parkCore.ParkCore;
import net.ndgwebdesign.parkCore.audio.AudioManager;
import net.ndgwebdesign.parkCore.audio.AudioRegion;
import net.ndgwebdesign.parkCore.audio.AudioRegionManager;
import net.ndgwebdesign.parkCore.audio.WorldEditSelectionHelper;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AudioCommand implements CommandExecutor {

    private record BlockPos(String world, int x, int y, int z) {
    }

    private record PreviousRegionInfo(String regionName, String audioUrl, boolean loop) {
    }

    private static final Map<UUID, BlockPos> pos1 = new ConcurrentHashMap<>();
    private static final Map<UUID, BlockPos> pos2 = new ConcurrentHashMap<>();
    private static final Map<UUID, PreviousRegionInfo> previousRegionInfo = new ConcurrentHashMap<>();
    private static final Map<UUID, BukkitTask> pendingRestoreTasks = new ConcurrentHashMap<>();

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String[] forwarded = new String[args.length + 1];
        forwarded[0] = "audio";
        System.arraycopy(args, 0, forwarded, 1, args.length);
        return handle(sender, forwarded);
    }

    public boolean handle(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ComponentUtil.legacy("&cPlayers only."));
            return true;
        }

        if (args.length == 1) {
            if (!player.hasPermission("parkcore.audio.use")) {
                player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
                return true;
            }
            sendAudioLink(player);
            return true;
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "region" -> handleRegion(player, args);
            case "playregion" -> handlePlayRegion(player, args);
            case "play" -> handlePlay(player, args);
            default -> {
                sendUsage(player);
                yield true;
            }
        };
    }

    private void sendAudioLink(Player player) {
        String url = AudioManager.getClientUrl(player.getUniqueId());
        player.sendMessage(Component.text("Click to connect your audio:", NamedTextColor.GREEN));
        player.sendMessage(Component.text(url, NamedTextColor.YELLOW).clickEvent(ClickEvent.openUrl(url)));
    }

    private boolean handlePlay(Player player, String[] args) {
        if (!player.hasPermission("parkcore.audio.play")) {
            player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (args.length < 3) {
            player.sendMessage(ComponentUtil.legacy("&cUsage: /parkcore audio play <url>"));
            return true;
        }

        String audioUrl = String.join(" ", Arrays.copyOfRange(args, 2, args.length)).trim();
        if (!AudioManager.isAllowedAudioUrl(audioUrl)) {
            player.sendMessage(ComponentUtil.legacy("&cOnly http(s) direct audio files (.mp3/.ogg/.wav) or YouTube links are allowed."));
            return true;
        }

        AudioManager.sendPlayToSiteAsync(player.getUniqueId(), audioUrl)
                .whenComplete((sent, error) -> runIfOnline(player, () -> {
                    if (error != null || !Boolean.TRUE.equals(sent)) {
                        player.sendMessage(ComponentUtil.legacy("&cFailed to send audio."));
                        return;
                    }
                    player.sendMessage(ComponentUtil.legacy("&aAudio sent to your web client."));
                }));
        return true;
    }

    private boolean handleRegion(Player player, String[] args) {
        if (!player.hasPermission("parkcore.audio.admin")) {
            player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (args.length < 3) {
            sendRegionUsage(player);
            return true;
        }

        String sub = args[2].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "pos1" -> {
                Location loc = player.getLocation();
                pos1.put(player.getUniqueId(), new BlockPos(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()));
                player.sendMessage(ComponentUtil.legacy("&aAudio region pos1 set to &e"
                        + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()));
                yield true;
            }
            case "pos2" -> {
                Location loc = player.getLocation();
                pos2.put(player.getUniqueId(), new BlockPos(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()));
                player.sendMessage(ComponentUtil.legacy("&aAudio region pos2 set to &e"
                        + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()));
                yield true;
            }
            case "create" -> handleRegionCreate(player, args);
            case "worldedit", "we" -> handleRegionWorldEdit(player, args);
            case "delete" -> handleRegionDelete(player, args);
            case "list" -> handleRegionList(player);
            default -> {
                sendRegionUsage(player);
                yield true;
            }
        };
    }

    private boolean handleRegionCreate(Player player, String[] args) {
        if (args.length < 5) {
            player.sendMessage(ComponentUtil.legacy("&cUsage: /parkcore audio region create <name> <url> [loop:true|false]"));
            return true;
        }

        String regionName = args[3];
        if (!ComponentUtil.isValidKey(regionName)) {
            player.sendMessage(ComponentUtil.legacy("&cInvalid region name. Use letters, numbers, '-' or '_' only."));
            return true;
        }

        BlockPos p1 = pos1.get(player.getUniqueId());
        BlockPos p2 = pos2.get(player.getUniqueId());
        if (p1 == null || p2 == null) {
            player.sendMessage(ComponentUtil.legacy("&cSet both pos1 and pos2 first."));
            return true;
        }
        if (!p1.world().equalsIgnoreCase(p2.world())) {
            player.sendMessage(ComponentUtil.legacy("&cpos1 and pos2 must be in the same world."));
            return true;
        }

        ParsedAudioArg parsed = parseUrlAndLoop(args, 4);
        if (!AudioManager.isAllowedAudioUrl(parsed.url())) {
            player.sendMessage(ComponentUtil.legacy("&cOnly http(s) direct audio files (.mp3/.ogg/.wav) or YouTube links are allowed."));
            return true;
        }

        AudioRegionManager.addRegion(regionName, p1.world(),
                p1.x(), p1.y(), p1.z(), p2.x(), p2.y(), p2.z(),
                parsed.url(), parsed.loop());
        player.sendMessage(ComponentUtil.legacy("&aAudio region &e" + regionName.toLowerCase(Locale.ROOT)
                + " &acreated (loop=" + parsed.loop() + ")."));
        return true;
    }

    private boolean handleRegionWorldEdit(Player player, String[] args) {
        if (args.length < 5) {
            player.sendMessage(ComponentUtil.legacy("&cUsage: /parkcore audio region worldedit <name> <url> [loop:true|false]"));
            return true;
        }

        String regionName = args[3];
        if (!ComponentUtil.isValidKey(regionName)) {
            player.sendMessage(ComponentUtil.legacy("&cInvalid region name. Use letters, numbers, '-' or '_' only."));
            return true;
        }

        if (!Bukkit.getPluginManager().isPluginEnabled("WorldEdit")) {
            player.sendMessage(ComponentUtil.legacy("&cWorldEdit is not installed on this server."));
            return true;
        }

        ParsedAudioArg parsed = parseUrlAndLoop(args, 4);
        if (!AudioManager.isAllowedAudioUrl(parsed.url())) {
            player.sendMessage(ComponentUtil.legacy("&cOnly http(s) direct audio files (.mp3/.ogg/.wav) or YouTube links are allowed."));
            return true;
        }

        WorldEditSelectionHelper.SelectionResult result = WorldEditSelectionHelper.getSelection(player);
        if (result.bounds() == null) {
            player.sendMessage(ComponentUtil.legacy("&c" + result.errorMessage()));
            return true;
        }

        WorldEditSelectionHelper.SelectionBounds bounds = result.bounds();
        AudioRegionManager.addRegion(regionName, bounds.world(),
                bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX(), bounds.maxY(), bounds.maxZ(),
                parsed.url(), parsed.loop());
        player.sendMessage(ComponentUtil.legacy("&aAudio region &e" + regionName.toLowerCase(Locale.ROOT)
                + " &acreated from WorldEdit selection (loop=" + parsed.loop() + ")."));
        return true;
    }

    private boolean handleRegionDelete(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage(ComponentUtil.legacy("&cUsage: /parkcore audio region delete <name>"));
            return true;
        }

        String regionName = args[3];
        if (!AudioRegionManager.deleteRegion(regionName)) {
            player.sendMessage(ComponentUtil.legacy("&cAudio region &e" + regionName + " &cnot found."));
            return true;
        }

        player.sendMessage(ComponentUtil.legacy("&aAudio region &e" + regionName + " &adeleted."));
        return true;
    }

    private boolean handleRegionList(Player player) {
        List<AudioRegion> all = AudioRegionManager.getAllRegions();
        if (all.isEmpty()) {
            player.sendMessage(ComponentUtil.legacy("&eNo audio regions configured."));
            return true;
        }

        player.sendMessage(ComponentUtil.legacy("&eAudio Regions (" + all.size() + "):"));
        for (AudioRegion region : all) {
            player.sendMessage(ComponentUtil.legacy("&7- &f" + region.getName()
                    + " &8[" + region.getWorld() + ": "
                    + region.getMinX() + "," + region.getMinY() + "," + region.getMinZ()
                    + " -> " + region.getMaxX() + "," + region.getMaxY() + "," + region.getMaxZ() + "]"
                    + " &7loop=" + region.isLoop()));
        }
        return true;
    }

    private boolean handlePlayRegion(Player player, String[] args) {
        if (!player.hasPermission("parkcore.audio.admin")) {
            player.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (args.length < 4) {
            player.sendMessage(ComponentUtil.legacy("&cUsage: /parkcore audio playregion <region> <url>"));
            return true;
        }

        String regionName = args[2];
        AudioRegion region = AudioRegionManager.getRegion(regionName);
        if (region == null) {
            player.sendMessage(ComponentUtil.legacy("&cAudio region &e" + regionName + " &cnot found."));
            return true;
        }

        String audioUrl = String.join(" ", Arrays.copyOfRange(args, 3, args.length)).trim();
        if (!AudioManager.isAllowedAudioUrl(audioUrl)) {
            player.sendMessage(ComponentUtil.legacy("&cOnly http(s) direct audio files (.mp3/.ogg/.wav) or YouTube links are allowed."));
            return true;
        }

        int restoreSeconds = Math.max(1, ParkCore.getInstance().getConfig().getInt("audio.playregion_restore_seconds", 30));
        int affected = 0;

        for (Player target : Bukkit.getOnlinePlayers()) {
            Location loc = target.getLocation();
            if (loc.getWorld() == null || !region.contains(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ())) {
                continue;
            }
            affected++;
            UUID targetUuid = target.getUniqueId();

            previousRegionInfo.putIfAbsent(targetUuid, new PreviousRegionInfo(
                    region.getName(), region.getAudioUrl(), region.isLoop()));

            BukkitTask oldTask = pendingRestoreTasks.remove(targetUuid);
            if (oldTask != null) {
                oldTask.cancel();
            }

            AudioManager.sendPlayToSiteAsync(targetUuid, audioUrl, false);

            BukkitTask restoreTask = Bukkit.getScheduler().runTaskLater(ParkCore.getInstance(), () -> {
                pendingRestoreTasks.remove(targetUuid);
                PreviousRegionInfo prev = previousRegionInfo.remove(targetUuid);
                if (prev == null || !target.isOnline()) {
                    return;
                }
                AudioRegion currentRegion = AudioRegionManager.findRegion(target.getLocation());
                if (currentRegion != null && currentRegion.getName().equalsIgnoreCase(prev.regionName())
                        && !prev.audioUrl().isBlank()) {
                    AudioManager.sendPlayToSiteAsync(targetUuid, prev.audioUrl(), prev.loop());
                }
            }, restoreSeconds * 20L);
            pendingRestoreTasks.put(targetUuid, restoreTask);
        }

        player.sendMessage(ComponentUtil.legacy("&aPlaying override audio in region &e" + region.getName()
                + " &afor &e" + affected + " &aplayer(s)."));
        return true;
    }

    private record ParsedAudioArg(String url, boolean loop) {
    }

    private static ParsedAudioArg parseUrlAndLoop(String[] args, int urlStartIndex) {
        boolean loop = true;
        int endIndex = args.length;
        if (args.length > urlStartIndex + 1) {
            String last = args[args.length - 1].toLowerCase(Locale.ROOT);
            if (last.equals("true") || last.equals("false")) {
                loop = Boolean.parseBoolean(last);
                endIndex = args.length - 1;
            }
        }
        String url = String.join(" ", Arrays.copyOfRange(args, urlStartIndex, endIndex)).trim();
        return new ParsedAudioArg(url, loop);
    }

    private static void runIfOnline(Player player, Runnable action) {
        ParkCore plugin = ParkCore.getInstance();
        if (plugin == null || !plugin.isEnabled()) {
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                action.run();
            }
        });
    }

    private static void sendUsage(CommandSender sender) {
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio &7- Connect to audio client"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio play <url> &7- Play audio URL"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio playregion <region> <url> &7- Play audio in region"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio region <pos1|pos2|create|worldedit|delete|list>"));
    }

    private static void sendRegionUsage(CommandSender sender) {
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio region pos1"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio region pos2"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio region create <name> <url> [true|false]"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio region worldedit <name> <url> [true|false]"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio region delete <name>"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore audio region list"));
    }

    public static void handleQuit(UUID uuid) {
        pos1.remove(uuid);
        pos2.remove(uuid);
        previousRegionInfo.remove(uuid);
        BukkitTask task = pendingRestoreTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }

    public static void shutdown() {
        pos1.clear();
        pos2.clear();
        previousRegionInfo.clear();
        for (BukkitTask task : pendingRestoreTasks.values()) {
            task.cancel();
        }
        pendingRestoreTasks.clear();
    }
}
