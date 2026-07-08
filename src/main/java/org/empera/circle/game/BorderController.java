package org.empera.circle.game;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.empera.circle.config.ArenaConfig;

public class BorderController {

    private final JavaPlugin plugin;

    private World activeWorld;
    private double previousCenterX;
    private double previousCenterZ;
    private double previousSize;
    private BukkitTask shrinkTask;

    public BorderController(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Sets up the arena border and schedules the shrink. No-op if the arena has no border config. */
    public void apply(ArenaConfig arena) {
        reset();
        ArenaConfig.BorderConfig config = arena.getBorder();
        if (config == null || arena.getOrigin() == null) {
            return;
        }
        World world = Bukkit.getWorld(arena.getOrigin().world());
        if (world == null) {
            return;
        }
        WorldBorder border = world.getWorldBorder();
        activeWorld = world;
        previousCenterX = border.getCenter().getX();
        previousCenterZ = border.getCenter().getZ();
        previousSize = border.getSize();

        border.setCenter(config.centerX(), config.centerZ());
        border.setSize(config.initialSize());
        long delayTicks = 20L * Math.max(0, config.shrinkDelaySeconds());
        shrinkTask = Bukkit.getScheduler().runTaskLater(plugin,
                () -> border.setSize(config.finalSize(), Math.max(1, config.shrinkDurationSeconds())),
                delayTicks);
    }

    /** Restores the world border to its pre-match state and cancels a pending shrink. */
    public void reset() {
        if (shrinkTask != null) {
            shrinkTask.cancel();
            shrinkTask = null;
        }
        if (activeWorld != null) {
            WorldBorder border = activeWorld.getWorldBorder();
            border.setCenter(previousCenterX, previousCenterZ);
            border.setSize(previousSize);
            activeWorld = null;
        }
    }
}
