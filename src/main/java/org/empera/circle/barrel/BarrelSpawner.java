package org.empera.circle.barrel;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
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
import org.empera.circle.i18n.Messages;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class BarrelSpawner {

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final GameManager gameManager;
    private final Messages messages;
    private final LootService lootService = new LootService();
    private final Random random = new Random();
    private BukkitTask task;

    public BarrelSpawner(JavaPlugin plugin, ConfigManager configManager, GameManager gameManager,
                         Messages messages) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.gameManager = gameManager;
        this.messages = messages;
    }

    public void start() {
        stop();
        placeEmptyBarrels();
        long periodTicks = 20L * Math.max(5, plugin.getConfig().getInt("barrel-interval-seconds", 60));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::spawnBarrels, periodTicks, periodTicks);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        clearBarrels();
    }

    /** Match start: every barrel location gets a fresh empty barrel (loot arrives on the timer). */
    private void placeEmptyBarrels() {
        for (LocationConfig locationConfig : configManager.getBarrels()) {
            Block block = locationConfig.toBukkit().getBlock();
            block.setType(Material.BARREL);
            if (block.getState(false) instanceof Barrel barrel) {
                barrel.getInventory().clear();
            }
        }
    }

    /** Match end: remove the barrels entirely so no loot lingers into the next round. */
    private void clearBarrels() {
        for (LocationConfig locationConfig : configManager.getBarrels()) {
            Block block = locationConfig.toBukkit().getBlock();
            if (block.getType() == Material.BARREL) {
                if (block.getState(false) instanceof Barrel barrel) {
                    barrel.getInventory().clear();
                }
                block.setType(Material.AIR);
            }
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
        int itemsPerBarrel = Math.max(1, plugin.getConfig().getInt("items-per-barrel", 4));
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
            List<ItemStack> loot = lootService.rollLoot(configManager.getLootTiers(), elapsedSeconds, itemsPerBarrel);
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
            Location effectAt = location.clone().add(0.5, 1.0, 0.5);
            location.getWorld().spawnParticle(Particle.CLOUD, effectAt, 20, 0.3, 0.3, 0.3, 0.01);
            location.getWorld().playSound(effectAt, Sound.BLOCK_BARREL_OPEN, 1f, 1f);
            barrelsFilled++;
            itemsPlaced += loot.size();
        }
        if (barrelsFilled > 0) {
            Bukkit.broadcast(messages.msg("barrel.refreshed"));
        }
        plugin.getLogger().info("Barrel wave: filled " + barrelsFilled + " barrel(s) with "
                + itemsPlaced + " item(s) total at " + elapsedSeconds + "s elapsed.");
    }
}
