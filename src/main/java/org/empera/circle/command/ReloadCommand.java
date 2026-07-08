package org.empera.circle.command;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

public class ReloadCommand implements SubCommand {

    private final ConfigManager configManager;
    private final TeamManager teamManager;
    private final TeamColorRegistry colorRegistry;

    public ReloadCommand(ConfigManager configManager, TeamManager teamManager, TeamColorRegistry colorRegistry) {
        this.configManager = configManager;
        this.teamManager = teamManager;
        this.colorRegistry = colorRegistry;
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
        configManager.loadAll();
        teamManager.reload();
        colorRegistry.reload();
        sender.sendMessage(ChatColor.GREEN + "LastCircle yapılandırması yeniden yüklendi.");
        return true;
    }
}
