package org.empera.circle.kit;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/**
 * Named starting kits captured from a player's full inventory (armor and offhand included —
 * slots 0-40), stored in kits.yml. One kit is marked active and is handed to every player at
 * match start; admins can save any number of kits and switch between them.
 */
public class KitService {

    private static final int INVENTORY_SIZE = 41;

    private final JavaPlugin plugin;
    private final Map<String, ItemStack[]> kits = new LinkedHashMap<>();
    private String activeKit;

    public KitService(JavaPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    private File kitsFile() {
        return new File(plugin.getDataFolder(), "kits.yml");
    }

    public Set<String> getKitNames() {
        return kits.keySet();
    }

    public String getActiveKit() {
        return activeKit;
    }

    public boolean hasKit(String name) {
        return kits.containsKey(name);
    }

    public boolean setActiveKit(String name) {
        if (!kits.containsKey(name)) {
            return false;
        }
        activeKit = name;
        save();
        return true;
    }

    public void saveKit(String name, Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        ItemStack[] kit = new ItemStack[INVENTORY_SIZE];
        for (int slot = 0; slot < contents.length && slot < INVENTORY_SIZE; slot++) {
            if (contents[slot] != null && !contents[slot].getType().isAir()) {
                kit[slot] = contents[slot].clone();
            }
        }
        kits.put(name, kit);
        if (activeKit == null) {
            activeKit = name;
        }
        save();
    }

    public boolean deleteKit(String name) {
        if (kits.remove(name) == null) {
            return false;
        }
        if (name.equals(activeKit)) {
            activeKit = kits.isEmpty() ? null : kits.keySet().iterator().next();
        }
        save();
        return true;
    }

    /** Clears the player's inventory and applies the named kit. False if the kit doesn't exist. */
    public boolean applyKit(String name, Player player) {
        ItemStack[] kit = kits.get(name);
        if (kit == null) {
            return false;
        }
        ItemStack[] contents = new ItemStack[INVENTORY_SIZE];
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            contents[slot] = kit[slot] == null ? null : kit[slot].clone();
        }
        player.getInventory().setContents(contents);
        return true;
    }

    /** Clears the player's inventory and applies the active kit (if any is set). */
    public void applyActive(Player player) {
        player.getInventory().clear();
        if (activeKit != null) {
            applyKit(activeKit, player);
        }
    }

    public void load() {
        kits.clear();
        activeKit = null;
        File file = kitsFile();
        if (!file.exists()) {
            importLegacySingleKit();
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection kitsSection = yaml.getConfigurationSection("kits");
        if (kitsSection != null) {
            for (String name : kitsSection.getKeys(false)) {
                ConfigurationSection items = kitsSection.getConfigurationSection(name + ".items");
                ItemStack[] kit = readItems(items);
                if (kit != null) {
                    kits.put(name, kit);
                }
            }
        }
        String configured = yaml.getString("active-kit");
        if (configured != null && kits.containsKey(configured)) {
            activeKit = configured;
        } else if (!kits.isEmpty()) {
            activeKit = kits.keySet().iterator().next();
        }
    }

    /** Migrates the old single-kit kit.yml (pre-multi-kit) into kits.yml as "varsayilan". */
    private void importLegacySingleKit() {
        File legacy = new File(plugin.getDataFolder(), "kit.yml");
        if (!legacy.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(legacy);
        ItemStack[] kit = readItems(yaml.getConfigurationSection("items"));
        if (kit != null) {
            kits.put("varsayilan", kit);
            activeKit = "varsayilan";
            save();
            plugin.getLogger().info("Imported legacy kit.yml as kit 'varsayilan'.");
        }
    }

    private ItemStack[] readItems(ConfigurationSection items) {
        if (items == null) {
            return null;
        }
        ItemStack[] kit = new ItemStack[INVENTORY_SIZE];
        boolean any = false;
        for (String key : items.getKeys(false)) {
            try {
                int slot = Integer.parseInt(key);
                if (slot >= 0 && slot < INVENTORY_SIZE) {
                    kit[slot] = items.getItemStack(key);
                    any = true;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return any ? kit : null;
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("active-kit", activeKit);
        for (Map.Entry<String, ItemStack[]> entry : kits.entrySet()) {
            String base = "kits." + entry.getKey() + ".items.";
            ItemStack[] kit = entry.getValue();
            for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
                if (kit[slot] != null) {
                    yaml.set(base + slot, kit[slot]);
                }
            }
        }
        try {
            yaml.save(kitsFile());
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save kits.yml", e);
        }
    }
}
