package org.empera.circle.barrel;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Barrel;
import org.bukkit.block.BlockState;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;

import java.util.List;

public class BarrelSpawner {

    private static final long PERIOD_TICKS = 20L * 60L;
    private static final int ITEMS_PER_BARREL = 4;

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final GameManager gameManager;
    private final LootService lootService = new LootService();
    private BukkitTask task;

    public BarrelSpawner(JavaPlugin plugin, ConfigManager configManager, GameManager gameManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.gameManager = gameManager;
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::spawnBarrels, PERIOD_TICKS, PERIOD_TICKS);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void spawnBarrels() {
        if (gameManager.getState() != GameState.RUNNING) {
            return;
        }
        long elapsedSeconds = gameManager.getElapsedSeconds();
        for (LocationConfig locationConfig : configManager.getBarrels()) {
            Location location = locationConfig.toBukkit();
            location.getBlock().setType(Material.BARREL);
            BlockState state = location.getBlock().getState();
            if (!(state instanceof Barrel barrel)) {
                continue;
            }
            List<ItemStack> loot = lootService.rollLoot(configManager.getLootTiers(), elapsedSeconds, ITEMS_PER_BARREL);
            barrel.getInventory().clear();
            for (ItemStack item : loot) {
                barrel.getInventory().addItem(item);
            }
            barrel.update();
        }
    }
}
