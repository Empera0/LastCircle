package org.empera.circle.scoreboard;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;
import org.empera.circle.i18n.Messages;
import org.empera.circle.team.CircleTeam;
import org.empera.circle.team.TeamManager;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Always-on sidebar: players arriving from the hub see the match state immediately. The title
 * suffix tracks the game state (waiting/starting/elapsed time/over); team rows show online
 * member counts while waiting and alive counts once the match runs.
 */
public class CircleScoreboard {

    private static final String OBJECTIVE_ID = "lastcircle";
    // Sidebar lines render as "prefix + entry + suffix"; the entry string itself is what's
    // shown, so each team gets a unique invisible color-code entry and the real name goes in
    // the (colored) prefix instead - a raw entry like "circle_team_red" would show up literally.
    private static final char[] INVISIBLE_ENTRY_CODES = "0123456789abcdef".toCharArray();

    private final JavaPlugin plugin;
    private final TeamManager teamManager;
    private final GameManager gameManager;
    private final Messages messages;
    private final Map<String, String> entryByTeamId = new LinkedHashMap<>();
    /** Last written score per entry so unchanged rows aren't re-sent to clients every second. */
    private final Map<String, Integer> lastScores = new LinkedHashMap<>();
    private Scoreboard scoreboard;
    private Objective objective;
    private BukkitTask task;

    public CircleScoreboard(JavaPlugin plugin, TeamManager teamManager, GameManager gameManager,
                            Messages messages) {
        this.plugin = plugin;
        this.teamManager = teamManager;
        this.gameManager = gameManager;
        this.messages = messages;
    }

    public void enable() {
        if (task != null) {
            return;
        }
        lastScores.clear();
        scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        objective = scoreboard.registerNewObjective(OBJECTIVE_ID, Criteria.DUMMY,
                Component.text("LastCircle", NamedTextColor.GOLD, TextDecoration.BOLD));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        for (Player player : Bukkit.getOnlinePlayers()) {
            apply(player);
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::refresh, 0L, 20L);
    }

    public void disable() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public void apply(Player player) {
        if (scoreboard != null) {
            player.setScoreboard(scoreboard);
        }
    }

    private void refresh() {
        if (scoreboard == null || objective == null) {
            return;
        }
        GameState state = gameManager.getState();
        objective.displayName(Component.text("LastCircle", NamedTextColor.GOLD, TextDecoration.BOLD)
                .append(Component.text(" (" + statusText(state) + ")", NamedTextColor.GRAY)));
        // During a match, show alive counts and drop teams that are out (0 alive). Outside a
        // match, show online member counts and drop empty teams. This makes eliminated/empty
        // teams disappear from the sidebar exactly as the arena slice collapses to bedrock.
        boolean running = state == GameState.RUNNING || state == GameState.STARTING;
        for (CircleTeam circleTeam : teamManager.getTeams().values()) {
            String entry = entryFor(circleTeam.getId());
            int score = running ? circleTeam.getAliveCount() : circleTeam.getOnlineMemberCount();
            if (score <= 0) {
                if (lastScores.remove(entry) != null) {
                    scoreboard.resetScores(entry);
                }
                continue;
            }
            Team weTeam = scoreboard.getTeam(circleTeam.getId());
            if (weTeam == null) {
                weTeam = scoreboard.registerNewTeam(circleTeam.getId());
                weTeam.addEntry(entry);
            }
            weTeam.color(circleTeam.getColor());
            weTeam.prefix(Component.text(circleTeam.getDisplayName() + " ", circleTeam.getColor()));
            Integer previous = lastScores.put(entry, score);
            if (previous == null || previous != score) {
                objective.getScore(entry).setScore(score);
            }
        }
    }

    private String statusText(GameState state) {
        return switch (state) {
            case WAITING, RESETTING -> messages.raw("sidebar.waiting");
            case STARTING -> messages.raw("sidebar.starting");
            case RUNNING -> formatElapsed(gameManager.getElapsedSeconds());
            case ENDED -> messages.raw("sidebar.ended");
        };
    }

    private String entryFor(String teamId) {
        return entryByTeamId.computeIfAbsent(teamId,
                id -> "§" + INVISIBLE_ENTRY_CODES[entryByTeamId.size() % INVISIBLE_ENTRY_CODES.length]);
    }

    private String formatElapsed(long elapsedSeconds) {
        long minutes = elapsedSeconds / 60;
        long seconds = elapsedSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }
}
