package org.empera.circle.listener;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;
import org.empera.circle.team.CircleTeam;
import org.empera.circle.team.TeamManager;

public class CountdownFreezeListener implements Listener {

    private final GameManager gameManager;
    private final TeamManager teamManager;

    public CountdownFreezeListener(GameManager gameManager, TeamManager teamManager) {
        this.gameManager = gameManager;
        this.teamManager = teamManager;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (gameManager.getState() != GameState.STARTING) {
            return;
        }
        if (!event.hasExplicitlyChangedPosition()) {
            return;
        }
        // Only match participants are pinned at their spawn - lobby bystanders keep walking.
        Player player = event.getPlayer();
        CircleTeam team = teamManager.getTeamOrNull(player.getUniqueId());
        if (team == null || !team.isAlive(player.getUniqueId())) {
            return;
        }
        // Pin the player's position but keep the new look direction so the freeze doesn't
        // fight the camera (cancelling outright would snap head rotation back too).
        Location from = event.getFrom();
        Location to = event.getTo();
        event.setTo(new Location(from.getWorld(), from.getX(), from.getY(), from.getZ(),
                to.getYaw(), to.getPitch()));
    }
}
