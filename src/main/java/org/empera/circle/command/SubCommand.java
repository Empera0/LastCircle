package org.empera.circle.command;

import org.bukkit.command.CommandSender;

import java.util.List;

public interface SubCommand {

    String name();

    /**
     * Blanket permission required for every action under this subcommand, or null if the
     * subcommand does its own finer-grained permission checks per action (e.g. team join
     * vs team admin actions).
     */
    String permission();

    String usage();

    boolean execute(CommandSender sender, String[] args);

    default List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}
