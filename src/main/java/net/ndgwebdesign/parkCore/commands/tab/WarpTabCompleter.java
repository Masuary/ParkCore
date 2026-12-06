package net.ndgwebdesign.parkCore.commands.tab;

import net.ndgwebdesign.parkCore.managers.WarpManager;
import net.ndgwebdesign.parkCore.objects.Warp;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WarpTabCompleter implements TabCompleter {

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> suggestions = new ArrayList<>();
        if (args.length == 1) {
            if (sender.hasPermission("parkcore.warp.create")) {
                suggestions.add("create");
            }
            if (sender.hasPermission("parkcore.warp.delete")) {
                suggestions.add("delete");
            }
            if (sender.hasPermission("parkcore.warp.use")) {
                for (Warp warp : WarpManager.getAllWarps()) {
                    suggestions.add(warp.getName());
                }
            }
            return filter(suggestions, args[0]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("delete") && sender.hasPermission("parkcore.warp.delete")) {
            for (Warp warp : WarpManager.getAllWarps()) {
                suggestions.add(warp.getName());
            }
            return filter(suggestions, args[1]);
        }

        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        return options.stream()
                .filter(opt -> opt.toLowerCase(Locale.ROOT).startsWith(lower))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
