package org.empera.circle.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.empera.circle.scoreboard.CircleScoreboard;
import org.empera.circle.team.TeamManager;

public class PlayerConnectionListener implements Listener {

    private final TeamManager teamManager;
    private final CircleScoreboard scoreboard;

    public PlayerConnectionListener(TeamManager teamManager, CircleScoreboard scoreboard) {
        this.teamManager = teamManager;
        this.scoreboard = scoreboard;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        scoreboard.apply(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        teamManager.leave(event.getPlayer().getUniqueId());
    }
}
