package org.empera.circle.listener;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.empera.circle.game.EliminationCause;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;
import org.empera.circle.team.CircleTeam;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

public class ColorDeathListener implements Listener {

    private final GameManager gameManager;
    private final TeamManager teamManager;
    private final TeamColorRegistry colorRegistry;

    public ColorDeathListener(GameManager gameManager, TeamManager teamManager, TeamColorRegistry colorRegistry) {
        this.gameManager = gameManager;
        this.teamManager = teamManager;
        this.colorRegistry = colorRegistry;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (gameManager.getState() != GameState.RUNNING) {
            return;
        }
        if (!event.hasChangedBlock()) {
            return;
        }

        Player player = event.getPlayer();
        CircleTeam playerTeam = teamManager.getTeam(player.getUniqueId()).orElse(null);
        if (playerTeam == null || !playerTeam.isAlive(player.getUniqueId())) {
            return;
        }

        Location to = event.getTo();
        if (to == null) {
            return;
        }
        CircleTeam blockTeam = colorRegistry.getTeamFor(to.clone().subtract(0, 1, 0).getBlock().getType());
        if (blockTeam != null && blockTeam != playerTeam) {
            gameManager.eliminate(player, EliminationCause.WRONG_COLOR);
        }
    }
}
