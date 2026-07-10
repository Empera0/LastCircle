package org.empera.circle.config;

import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.arena.ArenaManager;
import org.empera.circle.i18n.Messages;
import org.empera.circle.kit.KitService;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

/** Single reload path shared by /circle reload and the GUI reload button. */
public class ReloadService {

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final TeamManager teamManager;
    private final TeamColorRegistry colorRegistry;
    private final KitService kitService;
    private final Messages messages;
    private final ArenaManager arenaManager;

    public ReloadService(JavaPlugin plugin, ConfigManager configManager, TeamManager teamManager,
                         TeamColorRegistry colorRegistry, KitService kitService, Messages messages,
                         ArenaManager arenaManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.teamManager = teamManager;
        this.colorRegistry = colorRegistry;
        this.kitService = kitService;
        this.messages = messages;
        this.arenaManager = arenaManager;
    }

    public void reloadAll() {
        plugin.reloadConfig();
        configManager.loadAll();
        teamManager.reload();
        colorRegistry.reload();
        kitService.load();
        messages.load();
        arenaManager.clearClipboardCache();
    }
}
