package org.empera.circle.gui;

import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.arena.ArenaManager;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.game.GameManager;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

/** Bundles the managers every menu needs so menu constructors stay short. */
public record GuiServices(JavaPlugin plugin, ConfigManager config, TeamManager teams,
                          TeamColorRegistry colorRegistry, ArenaManager arenas, GameManager game,
                          ChatPrompt prompt) {
}
