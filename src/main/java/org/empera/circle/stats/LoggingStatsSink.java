package org.empera.circle.stats;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.game.EliminationCause;

import java.util.Collection;
import java.util.UUID;

/** Placeholder sink: writes match events to the console until the network/database backend exists. */
public class LoggingStatsSink implements StatsSink {

    private final JavaPlugin plugin;

    public LoggingStatsSink(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onMatchStart(String arenaName) {
        plugin.getLogger().info("[stats] match started on '" + arenaName + "'");
    }

    @Override
    public void onElimination(Player victim, EliminationCause cause, Player killer) {
        plugin.getLogger().info("[stats] " + victim.getName() + " eliminated (" + cause
                + (killer != null ? ", killer=" + killer.getName() : "") + ")");
    }

    @Override
    public void onTeamWin(String teamId, Collection<UUID> members) {
        plugin.getLogger().info("[stats] team '" + teamId + "' won with " + members.size() + " member(s)");
    }

    @Override
    public void onMatchEnd(String arenaName, String winnerTeamId) {
        plugin.getLogger().info("[stats] match on '" + arenaName + "' ended, winner="
                + (winnerTeamId == null ? "none" : winnerTeamId));
    }
}
