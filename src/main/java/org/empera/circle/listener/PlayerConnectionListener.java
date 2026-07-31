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
import org.empera.circle.game.LobbyService;
import org.empera.circle.gui.LobbyItems;
import org.empera.circle.scoreboard.CircleScoreboard;
import org.empera.circle.team.TeamManager;

public class PlayerConnectionListener implements Listener {

    private final JavaPlugin plugin;
    private final TeamManager teamManager;
    private final CircleScoreboard scoreboard;
    private final GameManager gameManager;
    private final LobbyService lobbyService;
    private final LobbyItems lobbyItems;

    public PlayerConnectionListener(JavaPlugin plugin, TeamManager teamManager, CircleScoreboard scoreboard,
                                    GameManager gameManager, LobbyService lobbyService, LobbyItems lobbyItems) {
        this.plugin = plugin;
        this.teamManager = teamManager;
        this.scoreboard = scoreboard;
        this.gameManager = gameManager;
        this.lobbyService = lobbyService;
        this.lobbyItems = lobbyItems;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        scoreboard.apply(player);
        GameState state = gameManager.getState();
        if (state == GameState.RUNNING || state == GameState.STARTING) {
            // Returned while still an alive participant (within the rejoin window): resume.
            if (gameManager.resumeParticipant(player)) {
                return;
            }
            // Was in the match but is now out (window closed, or grace off): spectate only.
            if (gameManager.isMatchQuitter(player.getUniqueId()) || gameManager.isEliminated(player)) {
                player.setGameMode(GameMode.SPECTATOR);
                return;
            }
        }
        // Everyone else (fresh joins from the hub, or joins outside a match) lands in the lobby
        // with the selector items. give() covers the lobby-not-set case; it is idempotent with
        // the one sendToLobby triggers.
        lobbyService.sendToLobby(player);
        lobbyItems.give(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        GameState state = gameManager.getState();
        if (state == GameState.RUNNING || state == GameState.STARTING) {
            // Countdown or match disconnect: kept during the rejoin window, eliminated after.
            // The next-tick win check covers the case where the quit empties the last team.
            gameManager.handleQuit(event.getPlayer());
            plugin.getServer().getScheduler().runTask(plugin, gameManager::checkWinCondition);
            return;
        }
        teamManager.leave(event.getPlayer().getUniqueId());
    }
}
