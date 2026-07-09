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
        String arenaName = args.length >= 1 ? args[0] : soleArenaName();
        if (arenaName == null) {
            sender.sendMessage(messages.msg("match.specify-arena"));
            return true;
        }
        if (gameManager.start(arenaName)) {
            sender.sendMessage(messages.msg("match.started", Placeholder.unparsed("arena", arenaName)));
        } else {
            sender.sendMessage(messages.msg("match.start-failed", Placeholder.unparsed("arena", arenaName)));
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
