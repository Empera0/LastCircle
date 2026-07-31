package org.empera.circle.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.game.GameManager;
import org.empera.circle.i18n.Messages;

import java.util.List;

public class MatchCommands implements SubCommand {

    public enum Mode {
        START,
        STOP
    }

    private final GameManager gameManager;
    private final ConfigManager configManager;
    private final Mode mode;
    private final Messages messages;

    public MatchCommands(GameManager gameManager, ConfigManager configManager, Mode mode, Messages messages) {
        this.gameManager = gameManager;
        this.configManager = configManager;
        this.mode = mode;
        this.messages = messages;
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
            sender.sendMessage(messages.msg("match.stopped"));
            return true;
        }
        // No arg = the configured active arena. An explicit arg still works (admin override).
        String arenaName = args.length >= 1 ? args[0] : configManager.getActiveArenaName();
        if (arenaName == null || arenaName.isBlank()) {
            sender.sendMessage(messages.msg("arena.no-active"));
            return true;
        }
        if (gameManager.start(arenaName)) {
            sender.sendMessage(messages.msg("match.started", Placeholder.unparsed("arena", arenaName)));
        } else {
            sender.sendMessage(messages.msg("match.start-failed", Placeholder.unparsed("arena", arenaName)));
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (mode == Mode.START && args.length == 1) {
            return List.copyOf(configManager.getArenas().keySet());
        }
        return List.of();
    }
}
