package org.empera.circle.command;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.game.GameManager;

import java.util.List;

public class MatchCommands implements SubCommand {

    public enum Mode {
        START,
        STOP
    }

    private final GameManager gameManager;
    private final ConfigManager configManager;
    private final Mode mode;
    private final Runnable afterAction;

    public MatchCommands(GameManager gameManager, ConfigManager configManager, Mode mode, Runnable afterAction) {
        this.gameManager = gameManager;
        this.configManager = configManager;
        this.mode = mode;
        this.afterAction = afterAction;
    }

    @Override
    public String name() {
        return mode == Mode.START ? "start" : "stop";
    }

    @Override
    public String permission() {
        return "lastcircle.command.match";
    }

    @Override
    public String usage() {
        return mode == Mode.START ? "[arena]" : "";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (mode == Mode.STOP) {
            gameManager.stop();
            afterAction.run();
            sender.sendMessage(ChatColor.YELLOW + "Match stopped.");
            return true;
        }
        String arenaName = args.length >= 1 ? args[0] : soleArenaName();
        if (arenaName == null) {
            sender.sendMessage(ChatColor.RED + "Specify an arena: /circle start <arena>");
            return true;
        }
        boolean started = gameManager.start(arenaName);
        if (started) {
            afterAction.run();
            sender.sendMessage(ChatColor.GREEN + "Match started on arena '" + arenaName + "'.");
        } else {
            sender.sendMessage(ChatColor.RED + "Failed to start match on '" + arenaName + "'. Check the arena is fully configured.");
        }
        return true;
    }

    private String soleArenaName() {
        return configManager.getArenas().size() == 1
                ? configManager.getArenas().keySet().iterator().next()
                : null;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (mode == Mode.START && args.length == 1) {
            return List.copyOf(configManager.getArenas().keySet());
        }
        return List.of();
    }
}
