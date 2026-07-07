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
