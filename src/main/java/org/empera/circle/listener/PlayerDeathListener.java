package org.empera.circle.listener;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.TeamConfig;
import org.empera.circle.game.EliminationCause;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;
import org.empera.circle.team.CircleTeam;
import org.empera.circle.team.TeamManager;

public class PlayerDeathListener implements Listener {

    private final JavaPlugin plugin;
    private final GameManager gameManager;
    private final TeamManager teamManager;
    private final ConfigManager configManager;

    public PlayerDeathListener(JavaPlugin plugin, GameManager gameManager, TeamManager teamManager,
                               ConfigManager configManager) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.teamManager = teamManager;
        this.configManager = configManager;
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (gameManager.getState() != GameState.RUNNING) {
            return;
        }
        Player player = event.getPlayer();
        CircleTeam team = teamManager.getTeam(player.getUniqueId()).orElse(null);
        if (team == null || !team.isAlive(player.getUniqueId())) {
            return;
        }
        gameManager.eliminate(player, EliminationCause.COMBAT, player.getKiller());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (gameManager.getState() != GameState.RUNNING || !gameManager.isEliminated(player)) {
            return;
        }
        Location spectateAt = spectateLocation(player);
        if (spectateAt != null) {
            event.setRespawnLocation(spectateAt);
        }
        // The respawn event fires before the player entity is fully reset; changing the game
        // mode a tick later avoids it being overwritten by the respawn itself.
        plugin.getServer().getScheduler().runTask(plugin,
                () -> player.setGameMode(GameMode.SPECTATOR));
    }

    private Location spectateLocation(Player player) {
        CircleTeam team = teamManager.getTeam(player.getUniqueId()).orElse(null);
        if (team != null) {
            TeamConfig config = configManager.getTeams().get(team.getId());
            if (config != null && config.getSpawn() != null) {
                return config.getSpawn().toBukkit();
            }
        }
        if (gameManager.getActiveArena() != null && gameManager.getActiveArena().getOrigin() != null) {
            return gameManager.getActiveArena().getOrigin().toBukkit();
        }
        return null;
    }
}
