package org.empera.circle.listener;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;
import org.empera.circle.scoreboard.CircleScoreboard;
import org.empera.circle.team.TeamManager;

public class PlayerConnectionListener implements Listener {

    private final JavaPlugin plugin;
    private final TeamManager teamManager;
    private final CircleScoreboard scoreboard;
    private final GameManager gameManager;

    public PlayerConnectionListener(JavaPlugin plugin, TeamManager teamManager, CircleScoreboard scoreboard,
                                    GameManager gameManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
        this.scoreboard = scoreboard;
        this.gameManager = gameManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        scoreboard.apply(player);
        if (gameManager.getState() == GameState.RUNNING && gameManager.isEliminated(player)) {
            player.setGameMode(GameMode.SPECTATOR);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (gameManager.getState() == GameState.RUNNING) {
            // Mid-match disconnects keep their team membership and alive status so they can
            // reconnect and resume. The win check runs a tick later (the quitting player still
            // counts as online during this event) so a fully-offline team forfeits the match.
            plugin.getServer().getScheduler().runTask(plugin, gameManager::checkWinCondition);
            return;
        }
        teamManager.leave(event.getPlayer().getUniqueId());
    }
}
