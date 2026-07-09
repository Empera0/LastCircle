package org.empera.circle.kit;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

/**
 * Single global starting kit, captured from a player's full inventory (including armor and
 * offhand — slots 0-40) and stored in kit.yml as serialized ItemStacks.
 */
public class KitService {

    private static final int INVENTORY_SIZE = 41;

    private final JavaPlugin plugin;
    private ItemStack[] kit;

    public KitService(JavaPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    private File kitFile() {
        return new File(plugin.getDataFolder(), "kit.yml");
    }

    public boolean exists() {
        return kit != null;
    }

    public void saveFrom(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        kit = new ItemStack[INVENTORY_SIZE];
        YamlConfiguration yaml = new YamlConfiguration();
        for (int slot = 0; slot < contents.length && slot < INVENTORY_SIZE; slot++) {
            if (contents[slot] != null && !contents[slot].getType().isAir()) {
                kit[slot] = contents[slot].clone();
                yaml.set("items." + slot, contents[slot]);
            }
        }
        try {
            yaml.save(kitFile());
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save kit.yml", e);
        }
    }

    public void load() {
        kit = null;
        File file = kitFile();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection items = yaml.getConfigurationSection("items");
        if (items == null) {
            return;
        }
        ItemStack[] loaded = new ItemStack[INVENTORY_SIZE];
        boolean any = false;
        for (String key : items.getKeys(false)) {
            try {
                int slot = Integer.parseInt(key);
                if (slot >= 0 && slot < INVENTORY_SIZE) {
                    loaded[slot] = items.getItemStack(key);
                    any = true;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        if (any) {
            kit = loaded;
        }
    }

    /** Clears the player's inventory and applies the kit (if one is saved). */
    public void apply(Player player) {
        player.getInventory().clear();
        if (kit == null) {
            return;
        }
        ItemStack[] contents = new ItemStack[INVENTORY_SIZE];
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            contents[slot] = kit[slot] == null ? null : kit[slot].clone();
        }
        player.getInventory().setContents(contents);
    }
}
