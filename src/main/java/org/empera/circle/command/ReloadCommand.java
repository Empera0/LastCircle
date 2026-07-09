package org.empera.circle.command;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.i18n.Messages;
import org.empera.circle.kit.KitService;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

public class ReloadCommand implements SubCommand {

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final TeamManager teamManager;
    private final TeamColorRegistry colorRegistry;
    private final KitService kitService;
    private final Messages messages;

    public ReloadCommand(JavaPlugin plugin, ConfigManager configManager, TeamManager teamManager,
                         TeamColorRegistry colorRegistry, KitService kitService, Messages messages) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.teamManager = teamManager;
        this.colorRegistry = colorRegistry;
        this.kitService = kitService;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "reload";
    }

    @Override
    public String permission() {
        return "lastcircle.command.reload";
    }

    @Override
    public String usage() {
        return "";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        plugin.reloadConfig();
        configManager.loadAll();
        teamManager.reload();
        colorRegistry.reload();
        kitService.load();
        messages.load();
        sender.sendMessage(messages.msg("reload.done"));
        return true;
    }
}
