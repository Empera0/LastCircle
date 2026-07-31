package org.empera.circle.team;

import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.TeamConfig;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class TeamManager {

    private final ConfigManager configManager;
    private final Map<String, CircleTeam> teams = new LinkedHashMap<>();
    private final Map<UUID, String> playerTeams = new LinkedHashMap<>();

    public TeamManager(ConfigManager configManager) {
        this.configManager = configManager;
        reload();
    }

    public void reload() {
        Map<String, CircleTeam> previous = new LinkedHashMap<>(teams);
        teams.clear();
        for (TeamConfig config : configManager.getTeams().values()) {
            CircleTeam team = new CircleTeam(config.getId(), config.getDisplayName(), config.getColor());
            CircleTeam existing = previous.get(config.getId());
            if (existing != null) {
                for (UUID member : existing.getMembers()) {
                    team.addMember(member);
                    if (!existing.isAlive(member)) {
                        team.eliminate(member);
                    }
                }
            }
            teams.put(config.getId(), team);
        }
    }

    public Map<String, CircleTeam> getTeams() {
        return teams;
    }

    public Optional<CircleTeam> getTeam(String id) {
        return Optional.ofNullable(teams.get(id));
    }

    public Optional<CircleTeam> getTeam(UUID playerId) {
        String teamId = playerTeams.get(playerId);
        return teamId == null ? Optional.empty() : getTeam(teamId);
    }

    /** Allocation-free lookup for hot paths (move events fire this every block change). */
    public CircleTeam getTeamOrNull(UUID playerId) {
        String teamId = playerTeams.get(playerId);
        return teamId == null ? null : teams.get(teamId);
    }

    public CircleTeam getTeamByIdOrNull(String id) {
        return teams.get(id);
    }

    /**
     * Drops members that are no longer online. Called after each match so players who left
     * mid-match (e.g. sent back to the hub) don't accumulate in team rosters forever.
     */
    public void purgeOfflineMembers() {
        playerTeams.keySet().removeIf(uuid -> org.bukkit.Bukkit.getPlayer(uuid) == null);
        for (CircleTeam team : teams.values()) {
            for (UUID member : java.util.List.copyOf(team.getMembers())) {
                if (org.bukkit.Bukkit.getPlayer(member) == null) {
                    team.removeMember(member);
                }
            }
        }
    }

    /** Reason a join is rejected, or OK if it's allowed. */
    public enum JoinResult {
        OK,
        NO_SUCH_TEAM,
        TEAM_FULL,
        UNBALANCED
    }

    /**
     * Balanced team filling: a team may only grow to size {@code 1 + totalMembers/threshold},
     * where {@code threshold = teamCount/2} and {@code totalMembers} counts players already on
     * teams (excluding the joining player). So no team reaches 2 players until threshold players
     * have joined - they spread across empty teams first. {@code maxTeamSize} (0 = unlimited)
     * caps it further.
     */
    public JoinResult canJoin(UUID playerId, String teamId, int maxTeamSize) {
        CircleTeam target = teams.get(teamId);
        if (target == null) {
            return JoinResult.NO_SUCH_TEAM;
        }
        if (teamId.equals(playerTeams.get(playerId))) {
            return JoinResult.OK;
        }
        int targetNewSize = target.getMembers().size() + 1;
        if (maxTeamSize > 0 && targetNewSize > maxTeamSize) {
            return JoinResult.TEAM_FULL;
        }
        int threshold = Math.max(1, teams.size() / 2);
        int totalMembers = 0;
        for (CircleTeam t : teams.values()) {
            totalMembers += t.getMembers().size();
        }
        if (playerTeams.containsKey(playerId)) {
            totalMembers -= 1; // this player leaves their current team as part of the switch
        }
        int allowedMaxSize = 1 + (totalMembers / threshold);
        if (targetNewSize > allowedMaxSize) {
            return JoinResult.UNBALANCED;
        }
        return JoinResult.OK;
    }

    public boolean join(UUID playerId, String teamId) {
        CircleTeam team = teams.get(teamId);
        if (team == null) {
            return false;
        }
        leave(playerId);
        team.addMember(playerId);
        playerTeams.put(playerId, teamId);
        return true;
    }

    public void leave(UUID playerId) {
        String currentTeamId = playerTeams.remove(playerId);
        if (currentTeamId != null) {
            CircleTeam current = teams.get(currentTeamId);
            if (current != null) {
                current.removeMember(playerId);
            }
        }
    }

    public void resetForNewMatch() {
        for (CircleTeam team : teams.values()) {
            team.reviveAll();
        }
    }

    public long countTeamsWithAlivePlayers() {
        return teams.values().stream().filter(t -> t.getAliveCount() > 0).count();
    }
}
