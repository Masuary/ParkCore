package net.ndgwebdesign.parkCore.commands.tab;

import net.ndgwebdesign.parkCore.audio.AudioRegion;
import net.ndgwebdesign.parkCore.audio.AudioRegionManager;
import net.ndgwebdesign.parkCore.managers.AttractionConfigManager;
import net.ndgwebdesign.parkCore.managers.AttractionManager;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.objects.AttractionStatus;
import net.ndgwebdesign.parkCore.objects.Rank;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ParkCoreTabCompleter implements TabCompleter {

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>();
            subs.add("help");
            subs.add("info");
            if (sender.hasPermission("parkcore.attraction")) {
                subs.add("att");
            }
            if (hasAnyRankPerm(sender)) {
                subs.add("rank");
            }
            if (sender.hasPermission("parkcore.audio.use")
                    || sender.hasPermission("parkcore.audio.play")
                    || sender.hasPermission("parkcore.audio.admin")) {
                subs.add("audio");
            }
            if (sender.hasPermission("parkcore.reload")) {
                subs.add("reload");
            }
            return filter(subs, args[0]);
        }

        String root = args[0].toLowerCase(Locale.ROOT);
        if (root.equals("att") || root.equals("attraction")) {
            return completeAttraction(sender, args);
        }
        if (root.equals("rank")) {
            return completeRank(sender, args);
        }
        if (root.equals("audio")) {
            return completeAudio(sender, args);
        }
        return List.of();
    }

    private List<String> completeAttraction(CommandSender sender, String[] args) {
        if (!sender.hasPermission("parkcore.attraction")) {
            return List.of();
        }
        if (args.length == 2) {
            return filter(List.of("create", "delete", "status"), args[1]);
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        if (args.length == 3) {
            if (sub.equals("create")) {
                return filter(AttractionConfigManager.getRegions(), args[2]);
            }
            if (sub.equals("delete") || sub.equals("status")) {
                List<String> options = new ArrayList<>();
                for (Attraction attraction : AttractionManager.getAll()) {
                    options.add(attraction.getName());
                }
                if (sub.equals("delete")) {
                    options.addAll(AttractionConfigManager.getRegions());
                }
                return filter(options, args[2]);
            }
        }

        if (args.length == 4) {
            if (sub.equals("status")) {
                List<String> statuses = Arrays.stream(AttractionStatus.values())
                        .map(s -> s.name().toLowerCase(Locale.ROOT))
                        .toList();
                return filter(statuses, args[3]);
            }
            if (sub.equals("delete")) {
                return filter(AttractionConfigManager.getAttractions(args[2]), args[3]);
            }
        }
        return List.of();
    }

    private List<String> completeRank(CommandSender sender, String[] args) {
        if (args.length == 2) {
            List<String> subs = new ArrayList<>();
            if (sender.hasPermission("parkcore.rank.create")) {
                subs.add("create");
            }
            if (sender.hasPermission("parkcore.rank.delete")) {
                subs.add("delete");
            }
            if (sender.hasPermission("parkcore.rank.set")) {
                subs.add("set");
            }
            if (sender.hasPermission("parkcore.rank.info")) {
                subs.add("info");
            }
            if (sender.hasPermission("parkcore.rank.gui")) {
                subs.add("gui");
            }
            if (sender.hasPermission("parkcore.rank.permission")) {
                subs.add("perm");
            }
            return filter(subs, args[1]);
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        if (args.length == 3) {
            if (sub.equals("delete") && sender.hasPermission("parkcore.rank.delete")) {
                return filter(RankManager.getAllRanks().stream()
                        .map(Rank::getName)
                        .filter(name -> !RankManager.DEFAULT_RANK.equals(name))
                        .toList(), args[2]);
            }
            if ((sub.equals("set") && sender.hasPermission("parkcore.rank.set"))
                    || (sub.equals("info") && sender.hasPermission("parkcore.rank.info"))
                    || (sub.equals("gui") && sender.hasPermission("parkcore.rank.gui"))) {
                return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[2]);
            }
            if ((sub.equals("perm") || sub.equals("permission")) && sender.hasPermission("parkcore.rank.permission")) {
                return filter(List.of("add", "remove"), args[2]);
            }
        }

        if (args.length == 4) {
            if (sub.equals("set") && sender.hasPermission("parkcore.rank.set")) {
                return filter(RankManager.getAllRanks().stream().map(Rank::getName).toList(), args[3]);
            }
            if ((sub.equals("perm") || sub.equals("permission")) && sender.hasPermission("parkcore.rank.permission")) {
                return filter(RankManager.getAllRanks().stream().map(Rank::getName).toList(), args[3]);
            }
        }

        if (args.length == 5 && (sub.equals("perm") || sub.equals("permission"))
                && sender.hasPermission("parkcore.rank.permission")
                && args[2].equalsIgnoreCase("remove")) {
            Rank rank = RankManager.getRank(args[3]);
            if (rank != null) {
                return filter(new ArrayList<>(rank.getPermissions()), args[4]);
            }
        }

        return List.of();
    }

    private List<String> completeAudio(CommandSender sender, String[] args) {
        if (args.length == 2) {
            List<String> subs = new ArrayList<>();
            if (sender.hasPermission("parkcore.audio.play")) {
                subs.add("play");
            }
            if (sender.hasPermission("parkcore.audio.admin")) {
                subs.add("playregion");
                subs.add("region");
            }
            return filter(subs, args[1]);
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        if (sub.equals("playregion") && sender.hasPermission("parkcore.audio.admin") && args.length == 3) {
            return filter(AudioRegionManager.getAllRegions().stream().map(AudioRegion::getName).toList(), args[2]);
        }

        if (sub.equals("region") && sender.hasPermission("parkcore.audio.admin")) {
            if (args.length == 3) {
                return filter(List.of("pos1", "pos2", "create", "worldedit", "delete", "list"), args[2]);
            }
            String regionSub = args[2].toLowerCase(Locale.ROOT);
            if (args.length == 4 && regionSub.equals("delete")) {
                return filter(AudioRegionManager.getAllRegions().stream().map(AudioRegion::getName).toList(), args[3]);
            }
            if (args.length == 6 && (regionSub.equals("create") || regionSub.equals("worldedit") || regionSub.equals("we"))) {
                return filter(List.of("true", "false"), args[5]);
            }
        }

        return List.of();
    }

    private static boolean hasAnyRankPerm(CommandSender sender) {
        return sender.hasPermission("parkcore.rank.create")
                || sender.hasPermission("parkcore.rank.delete")
                || sender.hasPermission("parkcore.rank.set")
                || sender.hasPermission("parkcore.rank.info")
                || sender.hasPermission("parkcore.rank.gui")
                || sender.hasPermission("parkcore.rank.permission");
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        return options.stream()
                .distinct()
                .filter(opt -> opt.toLowerCase(Locale.ROOT).startsWith(lower))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
