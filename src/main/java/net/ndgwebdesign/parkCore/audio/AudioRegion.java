package net.ndgwebdesign.parkCore.audio;

public class AudioRegion {
    public final String name;
    public final String world;
    public final int minX;
    public final int minY;
    public final int minZ;
    public final int maxX;
    public final int maxY;
    public final int maxZ;
    public String audioUrl;
    public boolean loop;

    public AudioRegion(String name, String world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
            String audioUrl, boolean loop) {
        this.name = name;
        this.world = world;
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        this.audioUrl = audioUrl;
        this.loop = loop;
    }

    public boolean contains(String worldName, int x, int y, int z) {
        if (!world.equalsIgnoreCase(worldName)) {
            return false;
        }

        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }
}
