package org.empera.circle.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;
import org.empera.circle.game.PlacedBlockTracker;
import org.empera.circle.i18n.Messages;
import org.empera.circle.team.TeamManager;

/**
 * World protection: outside a running match (lobby, spectators, waiting players) nobody
 * modifies blocks. During a match, alive participants may place blocks and may break only
 * blocks players placed this match - never the pasted template. Explosions follow the same
 * rule. Holders of lastcircle.build (map editors) bypass everything.
 */
public class BuildProtectionListener implements Listener {

    private static final String BYPASS_PERMISSION = "lastcircle.build";

    private final GameManager gameManager;
    private final TeamManager teamManager;
    private final PlacedBlockTracker tracker;
    private final Messages messages;

    public BuildProtectionListener(GameManager gameManager, TeamManager teamManager,
                                   PlacedBlockTracker tracker, Messages messages) {
        this.gameManager = gameManager;
        this.teamManager = teamManager;
        this.tracker = tracker;
        this.messages = messages;
    }

    private boolean isAliveParticipant(Player player) {
        return gameManager.getState() == GameState.RUNNING
                && teamManager.getTeam(player.getUniqueId())
                .map(team -> team.isAlive(player.getUniqueId()))
                .orElse(false);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission(BYPASS_PERMISSION)) {
            return;
        }
        if (!isAliveParticipant(player)) {
            event.setCancelled(true);
            player.sendActionBar(messages.msg("protection.denied"));
            return;
        }
        tracker.add(event.getBlock());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission(BYPASS_PERMISSION)) {
            return;
        }
        if (!isAliveParticipant(player)) {
            event.setCancelled(true);
            player.sendActionBar(messages.msg("protection.denied"));
            return;
        }
        if (!tracker.contains(event.getBlock())) {
            event.setCancelled(true);
            player.sendActionBar(messages.msg("protection.template"));
            return;
        }
        tracker.remove(event.getBlock());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (!event.getPlayer().hasPermission(BYPASS_PERMISSION)
                && !isAliveParticipant(event.getPlayer())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(messages.msg("protection.denied"));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (!event.getPlayer().hasPermission(BYPASS_PERMISSION)
                && !isAliveParticipant(event.getPlayer())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(messages.msg("protection.denied"));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> !tracker.contains(block));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> !tracker.contains(block));
    }
}
