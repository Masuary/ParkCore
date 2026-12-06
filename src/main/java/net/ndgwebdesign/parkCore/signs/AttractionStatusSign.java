package net.ndgwebdesign.parkCore.signs;

import net.ndgwebdesign.parkCore.functions.UI.AttractionMenu;
import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.objects.AttractionStatus;
import net.ndgwebdesign.parkCore.utils.ComponentUtil;
import org.bukkit.Location;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;

public final class AttractionStatusSign {

    private AttractionStatusSign() {
    }

    public static void update(Location loc, Attraction attraction) {
        if (loc == null || loc.getWorld() == null || attraction == null) {
            return;
        }
        if (!loc.getWorld().isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
            return;
        }

        if (loc.getBlock().getState() instanceof Sign sign) {
            AttractionStatus status = attraction.getStatus();
            if (status == null) {
                status = AttractionStatus.CLOSED;
            }

            SignSide front = sign.getSide(Side.FRONT);
            front.line(0, ComponentUtil.legacy("&6[ParkCore]"));
            front.line(1, ComponentUtil.legacy("&eAttraction"));
            front.line(2, ComponentUtil.legacy("&f" + attraction.getName()));
            front.line(3, ComponentUtil.legacy(AttractionMenu.formatStatus(status)));
            sign.update(true);
        }
    }
}
