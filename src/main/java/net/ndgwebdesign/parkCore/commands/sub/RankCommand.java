package net.ndgwebdesign.parkCore.commands.sub;

import net.ndgwebdesign.parkCore.functions.UI.RankMenu;
import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.objects.Rank;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import net.ndgwebdesign.parkCore.utils.PermissionUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Set;

public class RankCommand {

    public boolean handle(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sendHelp(sender);
            return true;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        return switch (action) {
            case "create" -> handleCreate(sender, args);
            case "delete" -> handleDelete(sender, args);
            case "set" -> handleSet(sender, args);
            case "info" -> handleInfo(sender, args);
            case "gui" -> handleGui(sender, args);
            case "perm", "permission" -> handlePermission(sender, args);
            default -> {
                sendHelp(sender);
                yield true;
            }
        };
    }

    private boolean handlePermission(CommandSender sender, String[] args) {
        if (!sender.hasPermission("parkcore.rank.permission")) {
            sender.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (args.length < 5) {
            sender.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore rank perm <add|remove> <rank> <permission>"));
            return true;
        }

        String sub = args[2].toLowerCase(Locale.ROOT);
        String rankName = args[3].toLowerCase(Locale.ROOT);
        String permission = PermissionUtil.normalizePermission(args[4]);

        Rank rank = RankManager.getRank(rankName);
        if (rank == null) {
            sender.sendMessage(ComponentUtil.legacy("&cRank not found: &e" + rankName));
            return true;
        }

        if (sub.equals("add")) {
            if (!PermissionUtil.isValidPermission(permission)) {
                sender.sendMessage(ComponentUtil.legacy("&cInvalid permission node: &e" + permission));
                return true;
            }
            if (!RankManager.addPermission(rankName, permission)) {
                sender.sendMessage(ComponentUtil.legacy("&eRank &f" + rank.getName() + " &ealready has &f" + permission));
                return true;
            }
            sender.sendMessage(ComponentUtil.legacy("&aPermission &f" + permission + " &aadded to rank &e" + rank.getName()));
            return true;
        }

        if (sub.equals("remove")) {
            if (!RankManager.removePermission(rankName, permission)) {
                sender.sendMessage(ComponentUtil.legacy("&eRank &f" + rank.getName() + " &edoes not have direct permission &f" + permission));
                return true;
            }
            sender.sendMessage(ComponentUtil.legacy("&cPermission &f" + permission + " &cremoved from rank &e" + rank.getName()));
            return true;
        }

        sender.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore rank perm <add|remove> <rank> <permission>"));
        return true;
    }

    private boolean handleCreate(CommandSender sender, String[] args) {
        if (!sender.hasPermission("parkcore.rank.create")) {
            sender.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore rank create <name>"));
            return true;
        }

        String name = args[2].toLowerCase(Locale.ROOT);
        if (!ComponentUtil.isValidKey(name)) {
            sender.sendMessage(ComponentUtil.legacy("&cInvalid rank name. Use letters, numbers, '-' or '_' only."));
            return true;
        }

        if (RankManager.getRank(name) != null) {
            sender.sendMessage(ComponentUtil.legacy("&cRank &e" + name + " &calready exists."));
            return true;
        }

        RankManager.createRank(name);
        sender.sendMessage(ComponentUtil.legacy("&aRank &e" + name + " &acreated."));
        return true;
    }

    private boolean handleDelete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("parkcore.rank.delete")) {
            sender.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore rank delete <name>"));
            return true;
        }

        String name = args[2].toLowerCase(Locale.ROOT);
        if (RankManager.DEFAULT_RANK.equals(name)) {
            sender.sendMessage(ComponentUtil.legacy("&cYou cannot delete the default rank."));
            return true;
        }

        if (RankManager.getRank(name) == null) {
            sender.sendMessage(ComponentUtil.legacy("&cRank &e" + name + " &cdoes not exist."));
            return true;
        }

        RankManager.deleteRank(name);
        sender.sendMessage(ComponentUtil.legacy("&aRank &e" + name + " &adeleted. Affected players were reset to visitor."));
        return true;
    }

    private boolean handleSet(CommandSender sender, String[] args) {
        if (!sender.hasPermission("parkcore.rank.set")) {
            sender.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (args.length < 4) {
            sender.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore rank set <player> <rank>"));
            return true;
        }

        String targetName = args[2];
        String rankName = args[3].toLowerCase(Locale.ROOT);

        Rank rank = RankManager.getRank(rankName);
        if (rank == null) {
            sender.sendMessage(ComponentUtil.legacy("&cRank &e" + rankName + " &cdoes not exist."));
            return true;
        }

        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            if (!RankManager.setPlayerRank(targetName, rankName)) {
                sender.sendMessage(ComponentUtil.legacy("&cPlayer &e" + targetName + " &cwas not found (must be online or cached)."));
                return true;
            }
            sender.sendMessage(ComponentUtil.legacy("&aRank of &e" + targetName + " &aset to &f" + rank.getDisplayName()));
            return true;
        }

        RankManager.setPlayerRank(target, rankName);
        sender.sendMessage(ComponentUtil.legacy("&aRank of &e" + target.getName() + " &aset to &f" + rank.getDisplayName()));
        target.sendMessage(ComponentUtil.legacy("&aYour rank has been set to &f" + rank.getDisplayName()));
        return true;
    }

    private boolean handleInfo(CommandSender sender, String[] args) {
        if (!sender.hasPermission("parkcore.rank.info")) {
            sender.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore rank info <player>"));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(ComponentUtil.legacy("&cPlayer not online."));
            return true;
        }

        Rank rank = RankManager.getPlayerRank(target);
        if (rank == null) {
            sender.sendMessage(ComponentUtil.legacy("&cNo rank found for player."));
            return true;
        }

        sender.sendMessage(ComponentUtil.legacy("&7---- &eRank info &7----"));
        sender.sendMessage(ComponentUtil.legacy("&ePlayer: &f" + target.getName()));
        sender.sendMessage(ComponentUtil.legacy("&eRank: &f" + rank.getDisplayName() + " &7(" + rank.getName() + ")"));
        sender.sendMessage(ComponentUtil.legacy("&ePrefix: &f" + rank.getPrefix()));
        sender.sendMessage(ComponentUtil.legacy("&ePermissions:"));

        Set<String> permissions = RankManager.getAllPermissions(rank);
        for (String perm : permissions) {
            sender.sendMessage(ComponentUtil.legacy(" &8- &7" + perm));
        }

        return true;
    }

    private boolean handleGui(CommandSender sender, String[] args) {
        if (!sender.hasPermission("parkcore.rank.gui")) {
            sender.sendMessage(ComponentUtil.legacy("&cYou don't have permission."));
            return true;
        }

        if (!(sender instanceof Player staff)) {
            sender.sendMessage(ComponentUtil.legacy("&cOnly players can use this."));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(ComponentUtil.legacy("&eUsage: /parkcore rank gui <player>"));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            staff.sendMessage(ComponentUtil.legacy("&cPlayer not online."));
            return true;
        }

        RankMenu.open(staff, target, 0);
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore rank create <name>"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore rank delete <name>"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore rank set <player> <rank>"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore rank info <player>"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore rank gui <player>"));
        sender.sendMessage(ComponentUtil.legacy("&e/parkcore rank perm <add|remove> <rank> <permission>"));
    }
}
