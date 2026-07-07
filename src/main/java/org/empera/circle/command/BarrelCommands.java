package org.empera.circle.command;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;

import java.util.List;

public class BarrelCommands implements SubCommand {

    private final ConfigManager configManager;

    public BarrelCommands(ConfigManager configManager) {
        this.configManager = configManager;
    }

    @Override
    public String name() {
        return "barrel";
    }

    @Override
    public String permission() {
        return "lastcircle.command.barrel";
    }

    @Override
    public String usage() {
        return "<add|remove> ...";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            return false;
        }
        String action = args[0].toLowerCase();
        return switch (action) {
            case "add" -> add(sender);
            case "remove" -> remove(sender, args);
            default -> false;
        };
    }

    private boolean add(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can add a barrel location.");
            return true;
        }
        configManager.getBarrels().add(LocationConfig.fromBukkit(player.getLocation()));
        configManager.saveBarrels();
        sender.sendMessage(ChatColor.GREEN + "Added barrel location #" + (configManager.getBarrels().size() - 1) + ".");
        return true;
    }

    private boolean remove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            return false;
        }
        try {
            int index = Integer.parseInt(args[1]);
            if (index < 0 || index >= configManager.getBarrels().size()) {
                sender.sendMessage(ChatColor.RED + "Invalid barrel index.");
                return true;
            }
            configManager.getBarrels().remove(index);
            configManager.saveBarrels();
            sender.sendMessage(ChatColor.GREEN + "Removed barrel #" + index + ".");
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return List.of("add", "remove");
        }
        return List.of();
    }
}
