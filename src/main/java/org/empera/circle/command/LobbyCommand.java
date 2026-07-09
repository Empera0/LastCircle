package org.empera.circle.command;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.game.LobbyService;
import org.empera.circle.i18n.Messages;

import java.util.List;

public class LobbyCommand implements SubCommand {

    private final LobbyService lobbyService;
    private final Messages messages;

    public LobbyCommand(LobbyService lobbyService, Messages messages) {
        this.lobbyService = lobbyService;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "lobby";
    }

    @Override
    public String permission() {
        return "lastcircle.command.lobby";
    }

    @Override
    public String usage() {
        return "<set|tp>";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            return false;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.msg("general.players-only"));
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "set" -> {
                lobbyService.setLobby(player.getLocation());
                sender.sendMessage(messages.msg("lobby.set"));
                return true;
            }
            case "tp" -> {
                if (!lobbyService.isSet()) {
                    sender.sendMessage(messages.msg("lobby.not-set"));
                    return true;
                }
                lobbyService.sendToLobby(player);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return List.of("set", "tp");
        }
        return List.of();
    }
}
