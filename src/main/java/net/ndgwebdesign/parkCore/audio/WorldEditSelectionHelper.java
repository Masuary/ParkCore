package net.ndgwebdesign.parkCore.audio;

import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.bukkit.WorldEditPlugin;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class WorldEditSelectionHelper {

    public record SelectionBounds(String world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    }

    public record SelectionResult(SelectionBounds bounds, String errorMessage) {
    }

    private WorldEditSelectionHelper() {
    }

    public static SelectionResult getSelection(Player player) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("WorldEdit");
        if (!(plugin instanceof WorldEditPlugin worldEdit)) {
            return new SelectionResult(null, "WorldEdit is not available.");
        }

        try {
            LocalSession session = worldEdit.getSession(player);
            if (session == null) {
                return new SelectionResult(null, "No WorldEdit session found.");
            }

            Region selection = session.getSelection(BukkitAdapter.adapt(player.getWorld()));
            if (selection == null) {
                return new SelectionResult(null, "No complete WorldEdit selection found.");
            }

            BlockVector3 min = selection.getMinimumPoint();
            BlockVector3 max = selection.getMaximumPoint();
            SelectionBounds bounds = new SelectionBounds(
                    player.getWorld().getName(),
                    min.x(), min.y(), min.z(),
                    max.x(), max.y(), max.z()
            );
            return new SelectionResult(bounds, null);
        } catch (IncompleteRegionException e) {
            return new SelectionResult(null, "Your WorldEdit selection is incomplete.");
        }
    }
}
