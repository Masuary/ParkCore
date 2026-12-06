package net.ndgwebdesign.parkCore.utils;

import net.ndgwebdesign.parkCore.managers.RankManager;
import net.ndgwebdesign.parkCore.objects.Rank;
import org.bukkit.Bukkit;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class PermissionUtil {

    private static final Pattern PERMISSION_PATTERN = Pattern.compile("^(\\*|[a-zA-Z0-9_-]+(\\.[a-zA-Z0-9_*-]+)*)$");
    private static List<String> cachedPermissions;

    private PermissionUtil() {
    }

    public static List<String> getAllPermissions() {
        if (cachedPermissions != null) {
            return cachedPermissions;
        }

        Set<String> perms = new HashSet<>();

        for (Permission perm : Bukkit.getPluginManager().getPermissions()) {
            if (isValidPermission(perm.getName())) {
                perms.add(perm.getName());
            }
        }

        for (Plugin plugin : Bukkit.getPluginManager().getPlugins()) {
            for (Permission permission : plugin.getPluginMeta().getPermissions()) {
                if (isValidPermission(permission.getName())) {
                    perms.add(permission.getName());
                }
            }
        }

        for (Rank rank : RankManager.getAllRanks()) {
            for (String perm : rank.getPermissions()) {
                if (isValidPermission(perm)) {
                    perms.add(perm);
                }
            }
        }

        List<String> sorted = new ArrayList<>(perms);
        Collections.sort(sorted, String.CASE_INSENSITIVE_ORDER);
        cachedPermissions = List.copyOf(sorted);
        return cachedPermissions;
    }

    public static void invalidateCache() {
        cachedPermissions = null;
    }

    public static String getPluginFromPermission(String perm) {
        if (perm == null || !perm.contains(".")) {
            return "other";
        }
        return perm.split("\\.")[0].toLowerCase(Locale.ROOT);
    }

    public static String normalizePermission(String perm) {
        if (perm == null) {
            return "";
        }
        return ComponentUtil.stripColor(perm).trim();
    }

    public static boolean isValidPermission(String perm) {
        String clean = normalizePermission(perm);
        if (clean.isEmpty()) {
            return false;
        }
        return PERMISSION_PATTERN.matcher(clean).matches();
    }
}
