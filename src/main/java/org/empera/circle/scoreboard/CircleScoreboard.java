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
import org.empera.circle.team.CircleTeam;
import org.empera.circle.team.TeamManager;

public class CircleScoreboard {

    private static final String OBJECTIVE_ID = "lastcircle";

    private final JavaPlugin plugin;
    private final TeamManager teamManager;
    private Scoreboard scoreboard;
    private Objective objective;
    private BukkitTask task;

    public CircleScoreboard(JavaPlugin plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    public void enable() {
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
        for (CircleTeam circleTeam : teamManager.getTeams().values()) {
            String entry = scoreEntry(circleTeam.getId());
            Team weTeam = scoreboard.getTeam(circleTeam.getId());
            if (weTeam == null) {
                weTeam = scoreboard.registerNewTeam(circleTeam.getId());
                weTeam.addEntry(entry);
            }
            weTeam.displayName(Component.text(circleTeam.getDisplayName(), circleTeam.getColor()));
            objective.getScore(entry).setScore(circleTeam.getAliveCount());
        }
    }

    private String scoreEntry(String teamId) {
        return "circle_team_" + teamId;
    }
}
