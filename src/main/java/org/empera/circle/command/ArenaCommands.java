package org.empera.circle.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.arena.ArenaManager;
import org.empera.circle.config.ArenaConfig;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;
import org.empera.circle.i18n.Messages;

import java.io.IOException;
import java.util.List;

public class ArenaCommands implements SubCommand {

    private final ConfigManager configManager;
    private final ArenaManager arenaManager;
    private final Messages messages;

    public ArenaCommands(ConfigManager configManager, ArenaManager arenaManager, Messages messages) {
        this.configManager = configManager;
        this.arenaManager = arenaManager;
        this.messages = messages;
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
        return "<create|setschematic|setorigin|setborder|setactive|paste|reset> <name> ...";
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
            case "setactive" -> setActive(sender, name);
            case "paste", "reset" -> paste(sender, name);
            default -> false;
        };
    }

    private boolean setActive(CommandSender sender, String name) {
        if (!configManager.getArenas().containsKey(name)) {
            sender.sendMessage(messages.msg("arena.not-found", Placeholder.unparsed("name", name)));
            return true;
        }
        configManager.setActiveArenaName(name);
        sender.sendMessage(messages.msg("arena.set-active", Placeholder.unparsed("name", name)));
        return true;
    }

    private boolean create(CommandSender sender, String name) {
        if (configManager.getArenas().containsKey(name)) {
            sender.sendMessage(messages.msg("arena.exists", Placeholder.unparsed("name", name)));
            return true;
        }
        configManager.getArenas().put(name, new ArenaConfig(name));
        configManager.saveArenas();
        sender.sendMessage(messages.msg("arena.created", Placeholder.unparsed("name", name)));
        return true;
    }

    private boolean setSchematic(CommandSender sender, String name, String[] args) {
        if (args.length < 3) {
            return false;
        }
        ArenaConfig arena = configManager.getArenas().get(name);
        if (arena == null) {
            sender.sendMessage(messages.msg("arena.not-found", Placeholder.unparsed("name", name)));
            return true;
        }
        arena.setSchematicFile(args[2]);
        configManager.saveArenas();
        sender.sendMessage(messages.msg("arena.schematic-set",
                Placeholder.unparsed("name", name), Placeholder.unparsed("file", args[2])));
        return true;
    }

    private boolean setOrigin(CommandSender sender, String name, String[] args) {
        ArenaConfig arena = configManager.getArenas().get(name);
        if (arena == null) {
            sender.sendMessage(messages.msg("arena.not-found", Placeholder.unparsed("name", name)));
            return true;
        }
        LocationConfig origin;
        if (args.length >= 3 && args[2].equalsIgnoreCase("here")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(messages.msg("general.players-only"));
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
        sender.sendMessage(messages.msg("arena.origin-set", Placeholder.unparsed("name", name)));
        return true;
    }

    private boolean setBorder(CommandSender sender, String name, String[] args) {
        ArenaConfig arena = configManager.getArenas().get(name);
        if (arena == null) {
            sender.sendMessage(messages.msg("arena.not-found", Placeholder.unparsed("name", name)));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.msg("general.players-only"));
            return true;
        }
        if (args.length < 6) {
            sender.sendMessage(messages.msg("arena.border-usage", Placeholder.unparsed("name", name)));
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
        sender.sendMessage(messages.msg("arena.border-set",
                Placeholder.unparsed("name", name),
                Placeholder.unparsed("initial", args[2]), Placeholder.unparsed("final", args[3]),
                Placeholder.unparsed("delay", args[4]), Placeholder.unparsed("duration", args[5])));
        return true;
    }

    private boolean paste(CommandSender sender, String name) {
        ArenaConfig arena = configManager.getArenas().get(name);
        if (arena == null) {
            sender.sendMessage(messages.msg("arena.not-found", Placeholder.unparsed("name", name)));
            return true;
        }
        try {
            arenaManager.pasteArena(arena);
            sender.sendMessage(messages.msg("arena.pasted", Placeholder.unparsed("name", name)));
        } catch (IOException | IllegalStateException e) {
            sender.sendMessage(messages.msg("arena.paste-failed",
                    Placeholder.unparsed("error", String.valueOf(e.getMessage()))));
        }
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return List.of("create", "setschematic", "setorigin", "setborder", "setactive", "paste", "reset");
        }
        if (args.length == 2) {
            return List.copyOf(configManager.getArenas().keySet());
        }
        return List.of();
    }
}
