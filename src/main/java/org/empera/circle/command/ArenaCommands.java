package org.empera.circle.command;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.arena.ArenaManager;
import org.empera.circle.config.ArenaConfig;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;

import java.io.IOException;
import java.util.List;

public class ArenaCommands implements SubCommand {

    private final ConfigManager configManager;
    private final ArenaManager arenaManager;

    public ArenaCommands(ConfigManager configManager, ArenaManager arenaManager) {
        this.configManager = configManager;
        this.arenaManager = arenaManager;
    }

    @Override
    public String name() {
        return "arena";
    }

    @Override
    public String permission() {
        return "lastcircle.command.arena";
    }

    @Override
    public String usage() {
        return "<create|setschematic|setorigin|setborder|paste|reset> <name> ...";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 2) {
            return false;
        }
        String action = args[0].toLowerCase();
        String name = args[1];
        return switch (action) {
            case "create" -> create(sender, name);
            case "setschematic" -> setSchematic(sender, name, args);
            case "setorigin" -> setOrigin(sender, name, args);
            case "setborder" -> setBorder(sender, name, args);
            case "paste", "reset" -> paste(sender, name);
            default -> false;
        };
    }

    private boolean setBorder(CommandSender sender, String name, String[] args) {
        ArenaConfig arena = configManager.getArenas().get(name);
        if (arena == null) {
            sender.sendMessage(ChatColor.RED + "No such arena '" + name + "'.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can set the border (center = your position).");
            return true;
        }
        if (args.length < 6) {
            sender.sendMessage(ChatColor.RED + "Usage: /circle arena setborder " + name
                    + " <initialSize> <finalSize> <delaySeconds> <durationSeconds>");
            return true;
        }
        try {
            double initialSize = Double.parseDouble(args[2]);
            double finalSize = Double.parseDouble(args[3]);
            int delaySeconds = Integer.parseInt(args[4]);
            int durationSeconds = Integer.parseInt(args[5]);
            arena.setBorder(new ArenaConfig.BorderConfig(
                    player.getLocation().getX(), player.getLocation().getZ(),
                    initialSize, finalSize, delaySeconds, durationSeconds));
        } catch (NumberFormatException e) {
            return false;
        }
        configManager.saveArenas();
        sender.sendMessage(ChatColor.GREEN + "Border for '" + name + "' set: center = your position, "
                + args[2] + " -> " + args[3] + " blocks, delay " + args[4] + "s, duration " + args[5] + "s.");
        return true;
    }

    private boolean create(CommandSender sender, String name) {
        if (configManager.getArenas().containsKey(name)) {
            sender.sendMessage(ChatColor.RED + "Arena '" + name + "' already exists.");
            return true;
        }
        configManager.getArenas().put(name, new ArenaConfig(name));
        configManager.saveArenas();
        sender.sendMessage(ChatColor.GREEN + "Created arena '" + name + "'.");
        return true;
    }

    private boolean setSchematic(CommandSender sender, String name, String[] args) {
        if (args.length < 3) {
            return false;
        }
        ArenaConfig arena = configManager.getArenas().get(name);
        if (arena == null) {
            sender.sendMessage(ChatColor.RED + "No such arena '" + name + "'.");
            return true;
        }
        arena.setSchematicFile(args[2]);
        configManager.saveArenas();
        sender.sendMessage(ChatColor.GREEN + "Set schematic for '" + name + "' to " + args[2] + " (place it under plugins/LastCircle/schematics/).");
        return true;
    }

    private boolean setOrigin(CommandSender sender, String name, String[] args) {
        ArenaConfig arena = configManager.getArenas().get(name);
        if (arena == null) {
            sender.sendMessage(ChatColor.RED + "No such arena '" + name + "'.");
            return true;
        }
        LocationConfig origin;
        if (args.length >= 3 && args[2].equalsIgnoreCase("here")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ChatColor.RED + "Only players can use 'here'.");
                return true;
            }
            origin = LocationConfig.fromBukkit(player.getLocation());
        } else if (args.length >= 6) {
            try {
                origin = new LocationConfig(args[2], Double.parseDouble(args[3]),
                        Double.parseDouble(args[4]), Double.parseDouble(args[5]), 0f, 0f);
            } catch (NumberFormatException e) {
                return false;
            }
        } else {
            return false;
        }
        arena.setOrigin(origin);
        configManager.saveArenas();
        sender.sendMessage(ChatColor.GREEN + "Set origin for '" + name + "'.");
        return true;
    }

    private boolean paste(CommandSender sender, String name) {
        ArenaConfig arena = configManager.getArenas().get(name);
        if (arena == null) {
            sender.sendMessage(ChatColor.RED + "No such arena '" + name + "'.");
            return true;
        }
        try {
            arenaManager.pasteArena(arena);
            sender.sendMessage(ChatColor.GREEN + "Pasted arena '" + name + "'.");
        } catch (IOException | IllegalStateException e) {
            sender.sendMessage(ChatColor.RED + "Failed to paste arena: " + e.getMessage());
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return List.of("create", "setschematic", "setorigin", "setborder", "paste", "reset");
        }
        if (args.length == 2) {
            return List.copyOf(configManager.getArenas().keySet());
        }
        return List.of();
    }
}
