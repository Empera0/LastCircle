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

    private void checkWinCondition() {
        long teamsAlive = teamManager.countTeamsWithAlivePlayers();
        if (teamsAlive > 1) {
            return;
        }
        state = GameState.ENDED;
        teamManager.getTeams().values().stream()
                .filter(t -> t.getAliveCount() > 0)
                .findFirst()
                .ifPresentOrElse(
                        winner -> Bukkit.broadcast(Component.text(winner.getDisplayName() + " wins the match!")),
                        () -> Bukkit.broadcast(Component.text("The match ended with no winner.")));
    }
}
