package org.empera.circle.listener;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.TeamConfig;
import org.empera.circle.game.EliminationCause;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;
import org.empera.circle.team.CircleTeam;
import org.empera.circle.team.TeamManager;

/**
 * Death-screen-free eliminations: lethal damage to a match participant is intercepted before
 * the player actually dies - their loot drops on the spot and they switch straight to
 * spectator where they fell. No death screen means no respawn, which also removes the
 * "respawn after the arena reset" glitch entirely. Totem holders are left to vanilla so the
 * totem can save them. The death/respawn handlers below remain as a safety net for deaths
 * that bypass damage events (e.g. /kill).
 */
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

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLethalDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (gameManager.getState() != GameState.RUNNING) {
            return;
        }
        CircleTeam team = teamManager.getTeamOrNull(player.getUniqueId());
        if (team == null || !team.isAlive(player.getUniqueId())) {
            return;
        }
        if (player.getHealth() - event.getFinalDamage() > 0) {
            return;
        }
        if (holdsTotem(player)) {
            // Let vanilla apply the damage so the totem pops and saves them.
            return;
        }
        event.setCancelled(true);

        Player killer = resolveKiller(event);
        dropInventory(player);
        player.setHealth(player.getAttribute(Attribute.MAX_HEALTH).getValue());
        player.setFoodLevel(20);
        player.setFireTicks(0);
        player.clearActivePotionEffects();
        gameManager.eliminate(player, killer != null ? EliminationCause.COMBAT : EliminationCause.MANUAL, killer);

        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            // Spectating from the void is useless - move them somewhere watchable.
            Location spectateAt = spectateLocation(player);
            if (spectateAt != null) {
                player.teleport(spectateAt);
            }
        }
    }

    private boolean holdsTotem(Player player) {
        return player.getInventory().getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING
                || player.getInventory().getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING;
    }

    private Player resolveKiller(EntityDamageEvent event) {
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) {
            return null;
        }
        if (byEntity.getDamager() instanceof Player direct) {
            return direct;
        }
        if (byEntity.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }

    private void dropInventory(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && !item.getType().isAir()) {
                player.getWorld().dropItemNaturally(player.getLocation(), item);
            }
        }
        player.getInventory().clear();
    }

    /** Safety net: deaths that skip damage events (e.g. /kill) still count as eliminations. */
    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (gameManager.getState() != GameState.RUNNING) {
            return;
        }
        Player player = event.getPlayer();
        CircleTeam team = teamManager.getTeamOrNull(player.getUniqueId());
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
        CircleTeam team = teamManager.getTeamOrNull(player.getUniqueId());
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
