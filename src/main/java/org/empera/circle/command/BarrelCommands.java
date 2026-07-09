package org.empera.circle.command;

import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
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
        return "<add [x y z]|remove <numara>>";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            return false;
        }
        String action = args[0].toLowerCase();
        return switch (action) {
            case "add" -> add(sender, args);
            case "remove" -> remove(sender, args);
            default -> false;
        };
    }

    private boolean add(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can add a barrel location.");
            return true;
        }
        Block barrelBlock;
        if (args.length >= 4) {
            try {
                barrelBlock = player.getWorld().getBlockAt(
                        Integer.parseInt(args[1]), Integer.parseInt(args[2]), Integer.parseInt(args[3]));
            } catch (NumberFormatException e) {
                return false;
            }
        } else {
            // Prefer the block the player is aiming at (the barrel goes on top of it, like
            // placing one by hand); fall back to the block they stand in if aiming at nothing.
            Block targeted = player.getTargetBlockExact(5);
            barrelBlock = targeted != null
                    ? targeted.getRelative(BlockFace.UP)
                    : player.getLocation().getBlock();
        }
        configManager.getBarrels().add(new LocationConfig(barrelBlock.getWorld().getName(),
                barrelBlock.getX(), barrelBlock.getY(), barrelBlock.getZ(), 0f, 0f));
        configManager.saveBarrels();
        sender.sendMessage(ChatColor.GREEN + "Added barrel #" + (configManager.getBarrels().size() - 1)
                + " at " + barrelBlock.getX() + ", " + barrelBlock.getY() + ", " + barrelBlock.getZ() + ".");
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
