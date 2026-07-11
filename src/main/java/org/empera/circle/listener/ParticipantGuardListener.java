package org.empera.circle.listener;

import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;
import org.empera.circle.i18n.Messages;
import org.empera.circle.team.CircleTeam;
import org.empera.circle.team.TeamManager;

/**
 * Keeps bystanders out of the match: only alive participants of a running match can take or
 * deal damage, loot containers (barrels), pick up items, or lose hunger. Everyone else -
 * lobby players waiting for the next round, spectators, wanderers who stroll into the arena -
 * is inert. Map editors with lastcircle.build bypass the container/pickup rules.
 */
public class ParticipantGuardListener implements Listener {

    private static final String BYPASS_PERMISSION = "lastcircle.build";

    private final GameManager gameManager;
    private final TeamManager teamManager;
    private final Messages messages;

    public ParticipantGuardListener(GameManager gameManager, TeamManager teamManager, Messages messages) {
        this.gameManager = gameManager;
        this.teamManager = teamManager;
        this.messages = messages;
    }

    private boolean isAliveParticipant(Player player) {
        if (gameManager.getState() != GameState.RUNNING) {
            return false;
        }
        CircleTeam team = teamManager.getTeamOrNull(player.getUniqueId());
        return team != null && team.isAlive(player.getUniqueId());
    }

    /** Non-participants are invulnerable (lobby god-mode; also covers the start countdown). */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player victim && !isAliveParticipant(victim)) {
            event.setCancelled(true);
        }
    }

    /** Non-participants can't deal damage either - punches and projectiles alike. */
    @EventHandler(ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        Player damager = null;
        if (event.getDamager() instanceof Player direct) {
            damager = direct;
        } else if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            damager = shooter;
        }
        if (damager != null && !isAliveParticipant(damager)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player
                && !isAliveParticipant(player)
                && !player.hasPermission(BYPASS_PERMISSION)) {
            event.setCancelled(true);
        }
    }

    /** Bystanders can't open barrels/chests and steal match loot. */
    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
            return;
        }
        Player player = event.getPlayer();
        if (isAliveParticipant(player) || player.hasPermission(BYPASS_PERMISSION)) {
            return;
        }
        if (event.getClickedBlock().getState(false) instanceof Container) {
            event.setCancelled(true);
            player.sendActionBar(messages.msg("protection.denied"));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player && !isAliveParticipant(player)) {
            event.setCancelled(true);
        }
    }
}
