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
    /** Fires when the match-start rejoin window closes to eliminate players who never returned. */
    private BukkitTask graceExpiryTask;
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
        cancelGraceExpiry();
        teamManager.resetForNewMatch();
        collapseEmptyTeams();
        teleportTeamsToSpawns();
        beginCountdown();
        onMatchStart.run();
        return true;
    }

    /**
     * Teams with no online members at match start have their color blocks turned to bedrock
     * right away, so their slice is neutral walkable ground and never a lethal color for the
     * players who are actually in the match. Silent (no broadcast) - nobody's on those teams.
     */
    private void collapseEmptyTeams() {
        if (activeArena == null) {
            return;
        }
        for (CircleTeam team : teamManager.getTeams().values()) {
            if (team.hasOnlineMember()) {
                continue;
            }
            TeamConfig config = configManager.getTeams().get(team.getId());
            if (config == null || config.getColorBlocks().isEmpty()) {
                continue;
            }
            try {
                arenaManager.collapseTeamBlocks(activeArena, config.getColorBlocks());
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to collapse empty team '" + team.getId() + "'", e);
            }
        }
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
        scheduleGraceExpiry();
        // A player who left during the countdown may have emptied a team - end the match now
        // if only one team is left, instead of stalling forever waiting for an elimination.
        checkWinCondition();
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
        cancelGraceExpiry();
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
     * The rejoin window is a single span at match start: the countdown plus the first
     * grace-seconds of the running match. A player who disconnects while it's open keeps their
     * slot and can resume; once it closes, disconnects are instant eliminations. Config
     * rejoin.enabled=false disables it entirely.
     */
    private boolean isWithinGrace() {
        if (!configManager.isRejoinEnabled()) {
            return false;
        }
        if (state == GameState.STARTING) {
            return true;
        }
        if (state != GameState.RUNNING) {
            return false;
        }
        return System.currentTimeMillis() - matchStartMillis < 1000L * configManager.getRejoinGraceSeconds();
    }

    /**
     * Handles a disconnect during the countdown or match. Within the rejoin window the player
     * just keeps their slot (they can return); otherwise they're eliminated on the spot.
     */
    public void handleQuit(Player player) {
        if (state != GameState.RUNNING && state != GameState.STARTING) {
            return;
        }
        CircleTeam team = teamManager.getTeamOrNull(player.getUniqueId());
        if (team == null || !team.isAlive(player.getUniqueId())) {
            return;
        }
        if (isWithinGrace()) {
            return;
        }
        eliminateParticipant(team, player.getUniqueId(), player.getName());
    }

    /** Eliminates a participant (online or offline) and settles the match consequences. */
    private void eliminateParticipant(CircleTeam team, UUID id, String name) {
        if (!team.isAlive(id)) {
            return;
        }
        team.eliminate(id);
        teamManager.leave(id);
        matchQuitters.add(id);
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            online.setGameMode(GameMode.SPECTATOR);
        }
        Bukkit.broadcast(messages.msg("match.eliminated-disconnect", Placeholder.component("player",
                Component.text(name != null ? name : "?", team.getColor(), TextDecoration.BOLD))));
        if (state == GameState.RUNNING) {
            if (team.getAliveCount() == 0) {
                collapseSlice(team);
            }
            checkWinCondition();
        }
    }

    /** Grace window closed - eliminate every participant who is still offline. */
    private void expireGrace() {
        graceExpiryTask = null;
        if (state != GameState.RUNNING) {
            return;
        }
        for (CircleTeam team : teamManager.getTeams().values()) {
            for (UUID member : java.util.List.copyOf(team.getMembers())) {
                if (team.isAlive(member) && Bukkit.getPlayer(member) == null) {
                    eliminateParticipant(team, member, Bukkit.getOfflinePlayer(member).getName());
                }
            }
        }
    }

    /** A player returned; resume them if the match is active and they're still an alive participant. */
    public boolean resumeParticipant(Player player) {
        if (state != GameState.RUNNING && state != GameState.STARTING) {
            return false;
        }
        CircleTeam team = teamManager.getTeamOrNull(player.getUniqueId());
        if (team == null || !team.isAlive(player.getUniqueId())) {
            return false;
        }
        player.setGameMode(GameMode.SURVIVAL);
        Bukkit.broadcast(messages.msg("match.reconnected", Placeholder.component("player",
                Component.text(player.getName(), team.getColor(), TextDecoration.BOLD))));
        return true;
    }

    private void scheduleGraceExpiry() {
        cancelGraceExpiry();
        if (!configManager.isRejoinEnabled()) {
            return; // no window; disconnects already eliminate immediately
        }
        graceExpiryTask = Bukkit.getScheduler().runTaskLater(plugin, this::expireGrace,
                20L * configManager.getRejoinGraceSeconds());
    }

    private void cancelGraceExpiry() {
        if (graceExpiryTask != null) {
            graceExpiryTask.cancel();
            graceExpiryTask = null;
        }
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
                .filter(this::teamStillContending)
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

    /**
     * A team is still in the match if it has an alive member who is online, or (while the
     * rejoin window is open) an alive member who is offline but could still return.
     */
    private boolean teamStillContending(CircleTeam team) {
        boolean withinGrace = isWithinGrace();
        for (UUID member : team.getMembers()) {
            if (!team.isAlive(member)) {
                continue;
            }
            if (Bukkit.getPlayer(member) != null || withinGrace) {
                return true;
            }
        }
        return false;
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
