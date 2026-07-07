package org.empera.circle.team;

import org.bukkit.Material;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.TeamConfig;

import java.util.HashMap;
import java.util.Map;

public class TeamColorRegistry {

    private final ConfigManager configManager;
    private final TeamManager teamManager;
    private final Map<Material, String> materialToTeamId = new HashMap<>();

    public TeamColorRegistry(ConfigManager configManager, TeamManager teamManager) {
        this.configManager = configManager;
        this.teamManager = teamManager;
        reload();
    }

    public void reload() {
        materialToTeamId.clear();
        for (TeamConfig team : configManager.getTeams().values()) {
            for (Material material : team.getColorBlocks()) {
                materialToTeamId.put(material, team.getId());
            }
        }
    }

    public CircleTeam getTeamFor(Material material) {
        String teamId = materialToTeamId.get(material);
        return teamId == null ? null : teamManager.getTeam(teamId).orElse(null);
    }
}
