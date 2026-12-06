package net.ndgwebdesign.parkCore.objects;

import net.ndgwebdesign.parkCore.signs.AttractionStatusSign;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class Attraction {

    public record SignPosition(String world, int x, int y, int z) {
        public static SignPosition fromLocation(Location loc) {
            if (loc == null || loc.getWorld() == null) {
                return null;
            }
            return new SignPosition(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        }

        public Location toLocationIfLoaded() {
            World w = Bukkit.getWorld(world);
            if (w == null || !w.isChunkLoaded(x >> 4, z >> 4)) {
                return null;
            }
            return new Location(w, x, y, z);
        }
    }

    private final String name;
    private final String region;
    private volatile AttractionStatus status = AttractionStatus.CLOSED;
    private volatile Location location;
    private final Set<SignPosition> signs = new LinkedHashSet<>();

    public Attraction(String name, String region) {
        this.name = name;
        this.region = region;
    }

    public String getName() {
        return name;
    }

    public String getRegion() {
        return region;
    }

    public AttractionStatus getStatus() {
        return status;
    }

    public void setStatus(AttractionStatus status) {
        this.status = status == null ? AttractionStatus.CLOSED : status;
        updateSigns();
    }

    public void setStatusWithoutSignUpdate(AttractionStatus status) {
        this.status = status == null ? AttractionStatus.CLOSED : status;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public boolean addSign(SignPosition signPosition) {
        if (signPosition == null) {
            return false;
        }
        return signs.add(signPosition);
    }

    public boolean removeSign(SignPosition signPosition) {
        return signs.remove(signPosition);
    }

    public Set<SignPosition> getSigns() {
        return Collections.unmodifiableSet(signs);
    }

    public void updateSigns() {
        for (SignPosition pos : signs) {
            Location loc = pos.toLocationIfLoaded();
            if (loc != null) {
                AttractionStatusSign.update(loc, this);
            }
        }
    }
}
