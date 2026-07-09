package org.empera.circle.game;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.config.LocationConfig;

/**
 * Lobby location lives in the plugin's config.yml so it survives restarts and can be set
 * from both the command and the GUI.
 */
public class LobbyService {

    private final JavaPlugin plugin;

    public LobbyService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isSet() {
        return plugin.getConfig().isConfigurationSection("lobby");
    }

    public void setLobby(Location location) {
        LocationConfig config = LocationConfig.fromBukkit(location);
        plugin.getConfig().set("lobby.world", config.world());
        plugin.getConfig().set("lobby.x", config.x());
        plugin.getConfig().set("lobby.y", config.y());
        plugin.getConfig().set("lobby.z", config.z());
        plugin.getConfig().set("lobby.yaw", config.yaw());
        plugin.getConfig().set("lobby.pitch", config.pitch());
        plugin.saveConfig();
    }

    public Location getLobby() {
        if (!isSet()) {
            return null;
        }
        return new LocationConfig(
                plugin.getConfig().getString("lobby.world"),
                plugin.getConfig().getDouble("lobby.x"),
                plugin.getConfig().getDouble("lobby.y"),
                plugin.getConfig().getDouble("lobby.z"),
                (float) plugin.getConfig().getDouble("lobby.yaw"),
                (float) plugin.getConfig().getDouble("lobby.pitch")).toBukkit();
    }

    /** Teleports to the lobby in adventure mode with a cleared inventory. No-op if unset. */
    public void sendToLobby(Player player) {
        Location lobby;
        try {
            lobby = getLobby();
        } catch (IllegalStateException e) {
            plugin.getLogger().warning("Lobby world is not loaded: " + e.getMessage());
            return;
        }
        if (lobby == null) {
            return;
        }
        player.getInventory().clear();
        player.setGameMode(GameMode.ADVENTURE);
        player.setHealth(player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue());
        player.setFoodLevel(20);
        player.teleport(lobby);
    }
}
