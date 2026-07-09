package org.empera.circle.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.empera.circle.i18n.Messages;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CircleCommand implements CommandExecutor, TabCompleter {

    private final Messages messages;
    private final Map<String, SubCommand> subCommands = new LinkedHashMap<>();

    public CircleCommand(Messages messages) {
        this.messages = messages;
    }

    public void register(SubCommand subCommand) {
        subCommands.put(subCommand.name(), subCommand);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            SubCommand menu = subCommands.get("menu");
            if (menu != null && sender instanceof Player && sender.hasPermission(menu.permission())) {
                return menu.execute(sender, new String[0]);
            }
            sender.sendMessage(messages.msg("general.help",
                    Placeholder.unparsed("commands", String.join(", ", subCommands.keySet()))));
            return true;
        }
        SubCommand subCommand = subCommands.get(args[0].toLowerCase());
        if (subCommand == null) {
            sender.sendMessage(messages.msg("general.unknown-subcommand",
                    Placeholder.unparsed("sub", args[0])));
            return true;
        }
        if (subCommand.permission() != null && !sender.hasPermission(subCommand.permission())) {
            sender.sendMessage(messages.msg("general.no-permission"));
            return true;
        }
        String[] remaining = args.length > 1 ? Arrays.copyOfRange(args, 1, args.length) : new String[0];
        if (!subCommand.execute(sender, remaining)) {
            sender.sendMessage(messages.msg("general.usage",
                    Placeholder.unparsed("usage", "/circle " + subCommand.name() + " " + subCommand.usage())));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            return subCommands.keySet().stream().filter(n -> n.startsWith(prefix)).collect(Collectors.toList());
        }
        if (args.length > 1) {
            SubCommand subCommand = subCommands.get(args[0].toLowerCase());
            if (subCommand != null) {
                String[] remaining = Arrays.copyOfRange(args, 1, args.length);
                return subCommand.tabComplete(sender, remaining);
            }
        }
        return new ArrayList<>();
    }
}
