package org.empera.circle.config;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public record LocationConfig(String world, double x, double y, double z, float yaw, float pitch) {

    public static LocationConfig fromBukkit(Location location) {
        return new LocationConfig(location.getWorld().getName(), location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch());
    }

    public Location toBukkit() {
        World bukkitWorld = Bukkit.getWorld(world);
        if (bukkitWorld == null) {
            throw new IllegalStateException("World '" + world + "' is not loaded");
        }
        return new Location(bukkitWorld, x, y, z, yaw, pitch);
    }
}
