package org.empera.circle.game;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.empera.circle.arena.ArenaManager;
import org.empera.circle.config.ArenaConfig;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;
import org.empera.circle.config.TeamConfig;
import org.empera.circle.i18n.Messages;
import org.empera.circle.kit.KitService;
import org.empera.circle.stats.StatsSink;
import org.empera.circle.team.CircleTeam;
import org.empera.circle.team.TeamManager;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

public class GameManager {

    private static final Title.Times COUNTDOWN_TIMES =
            Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(100));
    private static final Title.Times ANNOUNCE_TIMES =
            Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(3), Duration.ofSeconds(1));

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final TeamManager teamManager;
    private final ArenaManager arenaManager;
    private final BorderController borderController;
    private final LobbyService lobbyService;
    private final KitService kitService;
    private final Messages messages;

    private GameState state = GameState.WAITING;
    private ArenaConfig activeArena;
    private long matchStartMillis;
    private BukkitTask countdownTask;
    private BukkitTask finishTask;
    /** Players who disconnected out of the running match - they may only spectate on rejoin. */
    private final java.util.Set<UUID> matchQuitters = new java.util.HashSet<>();
    private Runnable onMatchStart = () -> {
    };
    private Runnable onMatchStop = () -> {
    };
    private StatsSink statsSink = new StatsSink() {
    };

    public void setStatsSink(StatsSink statsSink) {
        this.statsSink = statsSink;
    }

    public GameManager(JavaPlugin plugin, ConfigManager configManager, TeamManager teamManager,
                       ArenaManager arenaManager, BorderController borderController,
                       LobbyService lobbyService, KitService kitService, Messages messages) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.teamManager = teamManager;
        this.arenaManager = arenaManager;
        this.borderController = borderController;
        this.lobbyService = lobbyService;
        this.kitService = kitService;
        this.messages = messages;
    }

    /**
     * Side effects to run when a match starts/stops (scoreboard, barrel timer). Kept as hooks
     * so both the commands and the GUI trigger identical behavior through a single path.
     */
    public void setLifecycleHooks(Runnable onMatchStart, Runnable onMatchStop) {
        this.onMatchStart = onMatchStart;
        this.onMatchStop = onMatchStop;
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
        if (state == GameState.RUNNING || state == GameState.RESETTING || state == GameState.STARTING) {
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
        matchQuitters.clear();
        teamManager.resetForNewMatch();
        teleportTeamsToSpawns();
        beginCountdown();
        onMatchStart.run();
        return true;
    }

    private void beginCountdown() {
        state = GameState.STARTING;
        int countdownSeconds = Math.max(0, plugin.getConfig().getInt("countdown-seconds", 10));
        if (countdownSeconds == 0) {
            beginRunning();
            return;
        }
        countdownTask = new BukkitRunnable() {
            private int remaining = countdownSeconds;

            @Override
            public void run() {
                if (remaining <= 0) {
                    cancel();
                    countdownTask = null;
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        player.showTitle(Title.title(
                                messages.msg("countdown.go"), Component.empty(), COUNTDOWN_TIMES));
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 2f);
                    }
                    beginRunning();
                    return;
                }
                NamedTextColor numberColor = remaining <= 3 ? NamedTextColor.RED : NamedTextColor.YELLOW;
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.showTitle(Title.title(
                            Component.text(remaining, numberColor, TextDecoration.BOLD),
                            messages.msg("countdown.starting"), COUNTDOWN_TIMES));
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
                }
                remaining--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void beginRunning() {
        state = GameState.RUNNING;
        matchStartMillis = System.currentTimeMillis();
        if (activeArena != null) {
            borderController.apply(activeArena);
            statsSink.onMatchStart(activeArena.getName());
        }
    }

    public void stop() {
        cancelCountdown();
        cancelFinish();
        borderController.reset();
        if (state == GameState.WAITING) {
            return;
        }
        finishMatch();
    }

    /**
     * Post-match teardown shared by manual stop and natural match end: everyone back to the
     * lobby, arena re-pasted for the next round, state back to WAITING so the auto-starter
     * (or an admin) can start the next match.
     */
    private void finishMatch() {
        // Everyone returns to the lobby - participants, quitter-spectators, and hub arrivals
        // who waited the match out. This is a dedicated game server; nobody stays behind.
        for (Player online : Bukkit.getOnlinePlayers()) {
            lobbyService.sendToLobby(online);
        }
        matchQuitters.clear();
        if (activeArena != null) {
            try {
                arenaManager.pasteArena(activeArena);
            } catch (IOException | IllegalStateException e) {
                plugin.getLogger().log(Level.SEVERE,
                        "Failed to reset arena '" + activeArena.getName() + "' after the match", e);
            }
        }
        // Players who disconnected mid-match (e.g. sent back to the hub) won't necessarily
        // return - drop them so team rosters don't grow forever on an always-on server.
        teamManager.purgeOfflineMembers();
        activeArena = null;
        state = GameState.WAITING;
        onMatchStop.run();
    }

    private void cancelCountdown() {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
    }

    private void cancelFinish() {
        if (finishTask != null) {
            finishTask.cancel();
            finishTask = null;
        }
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
                    kitService.applyActive(player);
                    player.teleport(spawn.toBukkit());
                }
            }
        }
    }

    public void eliminate(Player player, EliminationCause cause) {
        eliminate(player, cause, null);
    }

    public void eliminate(Player player, EliminationCause cause, Player killer) {
        if (state != GameState.RUNNING) {
            return;
        }
        CircleTeam team = teamManager.getTeamOrNull(player.getUniqueId());
        if (team == null || !team.isAlive(player.getUniqueId())) {
            return;
        }
        team.eliminate(player.getUniqueId());
        player.setGameMode(GameMode.SPECTATOR);
        statsSink.onElimination(player, cause, killer);

        player.getWorld().strikeLightningEffect(player.getLocation());
        Bukkit.broadcast(messages.msg(eliminationKey(cause), Placeholder.component("player",
                Component.text(player.getName(), team.getColor(), TextDecoration.BOLD))));
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.playSound(online.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.5f, 1.2f);
        }
        if (team.getAliveCount() == 0) {
            collapseSlice(team);
        }
        checkWinCondition();
    }

    /** Turns a fully eliminated team's color blocks into bedrock so their slice becomes neutral ground. */
    private void collapseSlice(CircleTeam team) {
        if (activeArena == null) {
            return;
        }
        TeamConfig config = configManager.getTeams().get(team.getId());
        if (config == null || config.getColorBlocks().isEmpty()) {
            return;
        }
        try {
            arenaManager.collapseTeamBlocks(activeArena, config.getColorBlocks());
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to collapse slice for team '" + team.getId() + "'", e);
            return;
        }
        Bukkit.broadcast(messages.msg("match.team-collapsed", Placeholder.component("team",
                Component.text(team.getDisplayName(), team.getColor(), TextDecoration.BOLD))));
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.playSound(online.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.4f, 1.5f);
        }
    }

    private String eliminationKey(EliminationCause cause) {
        return switch (cause) {
            case WRONG_COLOR -> "match.eliminated-wrong-color";
            case COMBAT -> "match.eliminated-combat";
            case DISCONNECT -> "match.eliminated-disconnect";
            case MANUAL -> "match.eliminated-manual";
        };
    }

    /**
     * Quitting mid-match is permanent for that match: the player is eliminated, removed from
     * the team, and remembered so a rejoin during the same match only spectates.
     */
    public void handleQuit(Player player) {
        if (state != GameState.RUNNING) {
            return;
        }
        if (teamManager.getTeam(player.getUniqueId()).isEmpty()) {
            return;
        }
        eliminate(player, EliminationCause.DISCONNECT);
        teamManager.leave(player.getUniqueId());
        matchQuitters.add(player.getUniqueId());
    }

    /** True if this player abandoned the currently running match by disconnecting. */
    public boolean isMatchQuitter(UUID playerId) {
        return matchQuitters.contains(playerId);
    }

    /** True if the player belongs to a team but has been eliminated from the running match. */
    public boolean isEliminated(Player player) {
        CircleTeam team = teamManager.getTeamOrNull(player.getUniqueId());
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
        borderController.reset();
        String arenaName = activeArena != null ? activeArena.getName() : "?";
        if (contenders.isEmpty()) {
            Bukkit.broadcast(messages.msg("match.no-winner"));
            statsSink.onMatchEnd(arenaName, null);
        } else {
            CircleTeam winner = contenders.get(0);
            celebrateWinner(winner);
            statsSink.onTeamWin(winner.getId(), winner.getMembers());
            statsSink.onMatchEnd(arenaName, winner.getId());
        }
        long delayTicks = 20L * Math.max(0, plugin.getConfig().getInt("post-match-delay-seconds", 10));
        finishTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            finishTask = null;
            if (state == GameState.ENDED) {
                finishMatch();
            }
        }, delayTicks);
    }

    private void celebrateWinner(CircleTeam winner) {
        Component winTitle = messages.msg("match.wins", Placeholder.component("team",
                Component.text(winner.getDisplayName(), winner.getColor(), TextDecoration.BOLD)));
        Bukkit.broadcast(winTitle);
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showTitle(Title.title(winTitle, messages.msg("match.win-subtitle"), ANNOUNCE_TIMES));
            online.playSound(online.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        }

        Color fireworkColor = Color.fromRGB(winner.getColor().value());
        new BukkitRunnable() {
            private int wavesLeft = 3;

            @Override
            public void run() {
                if (wavesLeft-- <= 0) {
                    cancel();
                    return;
                }
                for (UUID memberId : winner.getMembers()) {
                    Player member = Bukkit.getPlayer(memberId);
                    if (member == null || !winner.isAlive(memberId)) {
                        continue;
                    }
                    launchFirework(member.getLocation(), fireworkColor);
                }
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void launchFirework(Location location, Color color) {
        Firework firework = location.getWorld().spawn(location, Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();
        meta.addEffect(FireworkEffect.builder()
                .with(FireworkEffect.Type.BALL_LARGE)
                .withColor(color)
                .withFade(Color.WHITE)
                .flicker(true)
                .trail(true)
                .build());
        meta.setPower(1);
        firework.setFireworkMeta(meta);
    }
}
