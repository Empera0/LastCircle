package org.empera.circle.config;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

public class ConfigManager {

    private final JavaPlugin plugin;
    private final Map<String, ArenaConfig> arenas = new LinkedHashMap<>();
    private final Map<String, TeamConfig> teams = new LinkedHashMap<>();
    private final List<LocationConfig> barrels = new ArrayList<>();
    private final List<LootTier> lootTiers = new ArrayList<>();

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public Map<String, ArenaConfig> getArenas() {
        return arenas;
    }

    public Map<String, TeamConfig> getTeams() {
        return teams;
    }

    public List<LocationConfig> getBarrels() {
        return barrels;
    }

    public List<LootTier> getLootTiers() {
        return lootTiers;
    }

    // ---- config.yml accessors ----

    public int getMaxTeamSize() {
        return plugin.getConfig().getInt("max-team-size", 0);
    }

    public String getActiveArenaName() {
        return plugin.getConfig().getString("active-arena", "");
    }

    public void setActiveArenaName(String name) {
        plugin.getConfig().set("active-arena", name);
        plugin.saveConfig();
    }

    /** The single active arena, or null if none set / it doesn't exist. */
    public ArenaConfig getActiveArena() {
        String name = getActiveArenaName();
        return name == null || name.isBlank() ? null : arenas.get(name);
    }

    public boolean isRejoinEnabled() {
        return plugin.getConfig().getBoolean("rejoin.enabled", true);
    }

    public int getRejoinGraceSeconds() {
        return Math.max(1, plugin.getConfig().getInt("rejoin.grace-seconds", 20));
    }

    public void loadAll() {
        plugin.getDataFolder().mkdirs();
        loadArenas();
        loadTeams();
        loadBarrels();
        loadLoot();
    }

    // ---- arenas ----

    private File arenasFile() {
        return new File(plugin.getDataFolder(), "arenas.yml");
    }

    private void loadArenas() {
        arenas.clear();
        File file = arenasFile();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("arenas");
        if (section == null) {
            return;
        }
        for (String name : section.getKeys(false)) {
            ConfigurationSection arenaSection = section.getConfigurationSection(name);
            if (arenaSection == null) {
                continue;
            }
            ArenaConfig arena = new ArenaConfig(name);
            arena.setSchematicFile(arenaSection.getString("schematic"));
            arena.setOrigin(readLocation(arenaSection.getConfigurationSection("origin")));
            ConfigurationSection borderSection = arenaSection.getConfigurationSection("border");
            if (borderSection != null) {
                arena.setBorder(new ArenaConfig.BorderConfig(
                        borderSection.getDouble("center-x"), borderSection.getDouble("center-z"),
                        borderSection.getDouble("initial-size"), borderSection.getDouble("final-size"),
                        borderSection.getInt("shrink-delay-seconds"), borderSection.getInt("shrink-duration-seconds")));
            }
            arenas.put(name, arena);
        }
    }

    public void saveArenas() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (ArenaConfig arena : arenas.values()) {
            String path = "arenas." + arena.getName();
            yaml.set(path + ".schematic", arena.getSchematicFile());
            writeLocation(yaml, path + ".origin", arena.getOrigin());
            ArenaConfig.BorderConfig border = arena.getBorder();
            if (border != null) {
                yaml.set(path + ".border.center-x", border.centerX());
                yaml.set(path + ".border.center-z", border.centerZ());
                yaml.set(path + ".border.initial-size", border.initialSize());
                yaml.set(path + ".border.final-size", border.finalSize());
                yaml.set(path + ".border.shrink-delay-seconds", border.shrinkDelaySeconds());
                yaml.set(path + ".border.shrink-duration-seconds", border.shrinkDurationSeconds());
            }
        }
        save(yaml, arenasFile());
    }

    // ---- teams ----

    private File teamsFile() {
        return new File(plugin.getDataFolder(), "teams.yml");
    }

    private void loadTeams() {
        teams.clear();
        File file = teamsFile();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("teams");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection teamSection = section.getConfigurationSection(id);
            if (teamSection == null) {
                continue;
            }
            TeamConfig team = new TeamConfig(id, teamSection.getString("display-name", id));
            String colorName = teamSection.getString("color");
            if (colorName != null) {
                NamedTextColor color = NamedTextColor.NAMES.value(colorName.toLowerCase(Locale.ROOT));
                if (color != null) {
                    team.setColor(color);
                }
            }
            for (String materialName : teamSection.getStringList("color-blocks")) {
                Material material = Material.matchMaterial(materialName);
                if (material != null) {
                    team.getColorBlocks().add(material);
                }
            }
            ConfigurationSection spawnSection = teamSection.getConfigurationSection("spawn");
            if (spawnSection != null) {
                team.setSpawn(readLocation(spawnSection));
            }
            teams.put(id, team);
        }
    }

    public void saveTeams() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (TeamConfig team : teams.values()) {
            String path = "teams." + team.getId();
            yaml.set(path + ".display-name", team.getDisplayName());
            yaml.set(path + ".color", NamedTextColor.NAMES.keyOrThrow(team.getColor()));
            List<String> materials = new ArrayList<>();
            for (Material material : team.getColorBlocks()) {
                materials.add(material.name());
            }
            yaml.set(path + ".color-blocks", materials);
            if (team.getSpawn() != null) {
                writeLocation(yaml, path + ".spawn", team.getSpawn());
            }
        }
        save(yaml, teamsFile());
    }

    // ---- barrels ----

    private File barrelsFile() {
        return new File(plugin.getDataFolder(), "barrels.yml");
    }

    private void loadBarrels() {
        barrels.clear();
        File file = barrelsFile();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        List<Map<?, ?>> raw = yaml.getMapList("barrels");
        for (Map<?, ?> entry : raw) {
            barrels.add(new LocationConfig(
                    String.valueOf(entry.get("world")),
                    toDouble(entry.get("x")), toDouble(entry.get("y")), toDouble(entry.get("z")),
                    (float) toDouble(entry.get("yaw")), (float) toDouble(entry.get("pitch"))));
        }
    }

    public void saveBarrels() {
        YamlConfiguration yaml = new YamlConfiguration();
        List<Map<String, Object>> raw = new ArrayList<>();
        for (LocationConfig location : barrels) {
            // Barrels are block positions - yaw/pitch (player facing) are meaningless here,
            // so only the block coordinates are stored.
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("world", location.world());
            map.put("x", (int) location.x());
            map.put("y", (int) location.y());
            map.put("z", (int) location.z());
            raw.add(map);
        }
        yaml.set("barrels", raw);
        save(yaml, barrelsFile());
    }

    // ---- loot ----

    private File lootFile() {
        return new File(plugin.getDataFolder(), "loot.yml");
    }

    private void loadLoot() {
        lootTiers.clear();
        File file = lootFile();
        if (!file.exists()) {
            plugin.getLogger().warning("loot.yml not found - barrels will spawn empty.");
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        List<Map<?, ?>> tierMaps = yaml.getMapList("tiers");
        for (Map<?, ?> tierMap : tierMaps) {
            int minSeconds = toInt(tierMap.get("min-seconds"));
            List<WeightedItem> items = new ArrayList<>();
            Object itemsRaw = tierMap.get("items");
            if (itemsRaw instanceof List<?> itemList) {
                for (Object itemObj : itemList) {
                    if (!(itemObj instanceof Map<?, ?> itemMap)) {
                        continue;
                    }
                    Material material = Material.matchMaterial(String.valueOf(itemMap.get("material")));
                    if (material == null) {
                        continue;
                    }
                    items.add(new WeightedItem(material,
                            toInt(itemMap.get("min-amount")), toInt(itemMap.get("max-amount")),
                            toInt(itemMap.get("weight"))));
                }
            }
            lootTiers.add(new LootTier(minSeconds, items));
        }
        lootTiers.sort(Comparator.comparingInt(LootTier::minSecondsElapsed));
        int totalItems = lootTiers.stream().mapToInt(t -> t.items().size()).sum();
        plugin.getLogger().info("Loaded " + lootTiers.size() + " loot tier(s) with " + totalItems + " item entries.");
    }

    public void saveLoot() {
        YamlConfiguration yaml = new YamlConfiguration();
        List<Map<String, Object>> tierMaps = new ArrayList<>();
        for (LootTier tier : lootTiers) {
            Map<String, Object> tierMap = new LinkedHashMap<>();
            tierMap.put("min-seconds", tier.minSecondsElapsed());
            List<Map<String, Object>> itemMaps = new ArrayList<>();
            for (WeightedItem item : tier.items()) {
                Map<String, Object> itemMap = new LinkedHashMap<>();
                itemMap.put("material", item.material().name());
                itemMap.put("min-amount", item.minAmount());
                itemMap.put("max-amount", item.maxAmount());
                itemMap.put("weight", item.weight());
                itemMaps.add(itemMap);
            }
            tierMap.put("items", itemMaps);
            tierMaps.add(tierMap);
        }
        yaml.set("tiers", tierMaps);
        save(yaml, lootFile());
    }

    // ---- helpers ----

    private LocationConfig readLocation(ConfigurationSection section) {
        if (section == null) {
            return null;
        }
        return new LocationConfig(
                section.getString("world"),
                section.getDouble("x"), section.getDouble("y"), section.getDouble("z"),
                (float) section.getDouble("yaw"), (float) section.getDouble("pitch"));
    }

    private void writeLocation(YamlConfiguration yaml, String path, LocationConfig location) {
        if (location == null) {
            return;
        }
        yaml.set(path + ".world", location.world());
        yaml.set(path + ".x", location.x());
        yaml.set(path + ".y", location.y());
        yaml.set(path + ".z", location.z());
        yaml.set(path + ".yaw", location.yaw());
        yaml.set(path + ".pitch", location.pitch());
    }

    private double toDouble(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0.0;
    }

    private int toInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private void save(YamlConfiguration yaml, File file) {
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save " + file.getName(), e);
        }
    }
}
