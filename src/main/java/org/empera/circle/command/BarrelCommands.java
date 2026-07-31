package org.empera.circle.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;
import org.empera.circle.i18n.Messages;

import java.util.List;

public class BarrelCommands implements SubCommand {

    private final ConfigManager configManager;
    private final Messages messages;

    public BarrelCommands(ConfigManager configManager, Messages messages) {
        this.configManager = configManager;
        this.messages = messages;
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
        return "<add|addset <x> <y> <z>|remove <index>>";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            return false;
        }
        String action = args[0].toLowerCase();
        return switch (action) {
            case "add" -> addAtLook(sender);
            case "addset" -> addAtCoords(sender, args);
            case "remove" -> remove(sender, args);
            default -> false;
        };
    }

    /** Adds a barrel at the block the player is aiming at (on top of it), like placing by hand. */
    private boolean addAtLook(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.msg("general.players-only"));
            return true;
        }
        Block targeted = player.getTargetBlockExact(5);
        Block barrelBlock = targeted != null
                ? targeted.getRelative(BlockFace.UP)
                : player.getLocation().getBlock();
        saveBarrel(sender, barrelBlock);
        return true;
    }

    /** Adds a barrel at explicit coordinates in the sender's world. */
    private boolean addAtCoords(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.msg("general.players-only"));
            return true;
        }
        if (args.length < 4) {
            return false;
        }
        try {
            Block barrelBlock = player.getWorld().getBlockAt(
                    Integer.parseInt(args[1]), Integer.parseInt(args[2]), Integer.parseInt(args[3]));
            saveBarrel(sender, barrelBlock);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void saveBarrel(CommandSender sender, Block barrelBlock) {
        configManager.getBarrels().add(new LocationConfig(barrelBlock.getWorld().getName(),
                barrelBlock.getX(), barrelBlock.getY(), barrelBlock.getZ(), 0f, 0f));
        configManager.saveBarrels();
        sender.sendMessage(messages.msg("barrel.added",
                Placeholder.unparsed("index", String.valueOf(configManager.getBarrels().size() - 1)),
                Placeholder.unparsed("x", String.valueOf(barrelBlock.getX())),
                Placeholder.unparsed("y", String.valueOf(barrelBlock.getY())),
                Placeholder.unparsed("z", String.valueOf(barrelBlock.getZ()))));
    }

    private boolean remove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            return false;
        }
        try {
            int index = Integer.parseInt(args[1]);
            if (index < 0 || index >= configManager.getBarrels().size()) {
                sender.sendMessage(messages.msg("barrel.invalid-index"));
                return true;
            }
            configManager.getBarrels().remove(index);
            configManager.saveBarrels();
            sender.sendMessage(messages.msg("barrel.removed",
                    Placeholder.unparsed("index", String.valueOf(index))));
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return List.of("add", "addset", "remove");
        }
        return List.of();
    }
}
