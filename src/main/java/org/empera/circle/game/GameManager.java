package org.empera.circle.game;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.arena.ArenaManager;
import org.empera.circle.config.ArenaConfig;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;
import org.empera.circle.config.TeamConfig;
import org.empera.circle.team.CircleTeam;
import org.empera.circle.team.TeamManager;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

public class GameManager {

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final TeamManager teamManager;
    private final ArenaManager arenaManager;

    private GameState state = GameState.WAITING;
    private ArenaConfig activeArena;
    private long matchStartMillis;

    public GameManager(JavaPlugin plugin, ConfigManager configManager, TeamManager teamManager, ArenaManager arenaManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.teamManager = teamManager;
        this.arenaManager = arenaManager;
    }

    public GameState getState() {
        return state;
    }

    public ArenaConfig getActiveArena() {
        return activeArena;
    }

    public long getElapsedSeconds() {
        return state == GameState.RUNNING ? (System.currentTimeMillis() - matchStartMillis) / 1000L : 0L;
    }

    public boolean start(String arenaName) {
        if (state == GameState.RUNNING || state == GameState.RESETTING) {
            return false;
        }
        ArenaConfig arena = configManager.getArenas().get(arenaName);
        if (arena == null || !arena.isReady()) {
            return false;
        }
        state = GameState.RESETTING;
        activeArena = arena;
        try {
            arenaManager.pasteArena(arena);
        } catch (IOException | IllegalStateException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to paste arena '" + arenaName + "'", e);
            state = GameState.WAITING;
            return false;
        }
        teamManager.resetForNewMatch();
        teleportTeamsToSpawns();
        state = GameState.RUNNING;
        matchStartMillis = System.currentTimeMillis();
        return true;
    }

    public void stop() {
        state = GameState.ENDED;
        activeArena = null;
    }

    private void teleportTeamsToSpawns() {
        for (CircleTeam team : teamManager.getTeams().values()) {
            TeamConfig config = configManager.getTeams().get(team.getId());
            if (config == null || config.getSpawn() == null) {
                continue;
            }
            LocationConfig spawn = config.getSpawn();
            for (UUID memberId : team.getMembers()) {
                Player player = Bukkit.getPlayer(memberId);
                if (player != null) {
                    player.setGameMode(GameMode.SURVIVAL);
                    player.teleport(spawn.toBukkit());
                }
            }
        }
    }

    public void eliminate(Player player, EliminationCause cause) {
        if (state != GameState.RUNNING) {
            return;
        }
        CircleTeam team = teamManager.getTeam(player.getUniqueId()).orElse(null);
        if (team == null || !team.isAlive(player.getUniqueId())) {
            return;
        }
        team.eliminate(player.getUniqueId());
        player.setGameMode(GameMode.SPECTATOR);
        Bukkit.broadcast(Component.text(player.getName() + " was eliminated (" + cause + ")"));
        checkWinCondition();
    }

    /** True if the player belongs to a team but has been eliminated from the running match. */
    public boolean isEliminated(Player player) {
        CircleTeam team = teamManager.getTeam(player.getUniqueId()).orElse(null);
        return team != null && !team.isAlive(player.getUniqueId());
    }

    /**
     * Ends the match when at most one team still has online alive players. Counting only
     * online players means a team whose members all disconnected forfeits instead of
     * leaving the match stuck. Safe to call from any event (no-op unless RUNNING).
     */
    public void checkWinCondition() {
        if (state != GameState.RUNNING) {
            return;
        }
        List<CircleTeam> contenders = teamManager.getTeams().values().stream()
                .filter(t -> t.getOnlineAliveCount() > 0)
                .toList();
        if (contenders.size() > 1) {
            return;
        }
        state = GameState.ENDED;
        if (contenders.isEmpty()) {
            Bukkit.broadcast(Component.text("The match ended with no winner."));
        } else {
            Bukkit.broadcast(Component.text(contenders.get(0).getDisplayName() + " wins the match!"));
        }
    }
}
