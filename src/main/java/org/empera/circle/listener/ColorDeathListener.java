package org.empera.circle.listener;

import org.bukkit.Location;
import org.bukkit.block.Block;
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

    /**
     * How far below the player's feet to sample the supporting block. Small enough that a
     * player standing on a slab samples the slab itself (not the block hidden underneath),
     * and that an airborne player samples air instead of the floor a full block down.
     */
    private static final double SUPPORT_BLOCK_EPSILON = 0.0625;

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
        // Position gating instead of block gating: the landing move often stays within the
        // same block coordinates (e.g. y 64.7 -> 64.0), so a block-change gate would skip the
        // very tick the player touches down and they could stand on an enemy color unharmed.
        if (!event.hasExplicitlyChangedPosition()) {
            return;
        }

        Player player = event.getPlayer();
        // Airborne players haven't touched anything yet - jumping or falling across an enemy
        // color must not kill; only contact with the ground counts.
        if (!player.isOnGround()) {
            return;
        }
        // Allocation-free from here down: this handler runs on every position change of every
        // player, so no Optional and no Location.clone() on the hot path.
        CircleTeam playerTeam = teamManager.getTeamOrNull(player.getUniqueId());
        if (playerTeam == null || !playerTeam.isAlive(player.getUniqueId())) {
            return;
        }

        Location to = event.getTo();
        Block standingOn = to.getWorld().getBlockAt(to.getBlockX(),
                (int) Math.floor(to.getY() - SUPPORT_BLOCK_EPSILON), to.getBlockZ());
        CircleTeam blockTeam = colorRegistry.getTeamFor(standingOn.getType());
        if (blockTeam != null && blockTeam != playerTeam) {
            gameManager.eliminate(player, EliminationCause.WRONG_COLOR);
        }
    }
}
