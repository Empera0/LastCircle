package org.empera.circle.command;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.game.LobbyService;

import java.util.List;

public class LobbyCommand implements SubCommand {

    private final LobbyService lobbyService;

    public LobbyCommand(LobbyService lobbyService) {
        this.lobbyService = lobbyService;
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
            sender.sendMessage(ChatColor.RED + "Only players can use this.");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "set" -> {
                lobbyService.setLobby(player.getLocation());
                sender.sendMessage(ChatColor.GREEN + "Lobi konumu ayarlandı.");
                return true;
            }
            case "tp" -> {
                if (!lobbyService.isSet()) {
                    sender.sendMessage(ChatColor.RED + "Lobi henüz ayarlanmadı: /circle lobby set");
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
