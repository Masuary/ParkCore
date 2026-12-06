package net.ndgwebdesign.parkCore.api.dto;

import net.ndgwebdesign.parkCore.objects.Attraction;
import net.ndgwebdesign.parkCore.objects.AttractionStatus;
import org.bukkit.Location;

public class AttractionDTO {

    public String name;
    public String region;
    public AttractionStatus status;
    public String world;
    public double x;
    public double y;
    public double z;

    public static AttractionDTO from(Attraction attraction) {
        AttractionDTO dto = new AttractionDTO();
        dto.name = attraction.getName();
        dto.region = attraction.getRegion();
        dto.status = attraction.getStatus();

        Location loc = attraction.getLocation();
        if (loc != null && loc.getWorld() != null) {
            dto.world = loc.getWorld().getName();
            dto.x = loc.getX();
            dto.y = loc.getY();
            dto.z = loc.getZ();
        }
        return dto;
    }
}
