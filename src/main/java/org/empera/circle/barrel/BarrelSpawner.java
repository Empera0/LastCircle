package org.empera.circle.barrel;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class BarrelSpawner {

    private static final long PERIOD_TICKS = 20L * 60L;
    private static final int ITEMS_PER_BARREL = 4;

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final GameManager gameManager;
    private final LootService lootService = new LootService();
    private final Random random = new Random();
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
        if (configManager.getLootTiers().isEmpty()) {
            plugin.getLogger().warning("Barrels spawned with no loot: loot.yml has no tiers loaded.");
        }
        long elapsedSeconds = gameManager.getElapsedSeconds();
        int barrelsFilled = 0;
        int itemsPlaced = 0;
        for (LocationConfig locationConfig : configManager.getBarrels()) {
            Location location = locationConfig.toBukkit();
            Block block = location.getBlock();
            block.setType(Material.BARREL);
            // getState(false) returns the live block state; items added to a snapshot
            // (plain getState()) inventory are not reliably written back to the world.
            if (!(block.getState(false) instanceof Barrel barrel)) {
                continue;
            }
            List<ItemStack> loot = lootService.rollLoot(configManager.getLootTiers(), elapsedSeconds, ITEMS_PER_BARREL);
            Inventory inventory = barrel.getInventory();
            inventory.clear();
            // Scatter loot across random slots instead of packing it into the top row.
            List<Integer> slots = new ArrayList<>(inventory.getSize());
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                slots.add(slot);
            }
            Collections.shuffle(slots, random);
            for (int i = 0; i < loot.size() && i < slots.size(); i++) {
                inventory.setItem(slots.get(i), loot.get(i));
            }
            barrelsFilled++;
            itemsPlaced += loot.size();
        }
        plugin.getLogger().info("Barrel wave: filled " + barrelsFilled + " barrel(s) with "
                + itemsPlaced + " item(s) total at " + elapsedSeconds + "s elapsed.");
    }
}
