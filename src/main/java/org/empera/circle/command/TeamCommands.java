package org.empera.circle.command;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;
import org.empera.circle.config.TeamConfig;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class TeamCommands implements SubCommand {

    private static final String ADMIN_PERMISSION = "lastcircle.command.team";
    private static final String JOIN_PERMISSION = "lastcircle.command.join";

    private final ConfigManager configManager;
    private final TeamManager teamManager;
    private final TeamColorRegistry colorRegistry;

    public TeamCommands(ConfigManager configManager, TeamManager teamManager, TeamColorRegistry colorRegistry) {
        this.configManager = configManager;
        this.teamManager = teamManager;
        this.colorRegistry = colorRegistry;
    }

    @Override
    public String name() {
        return "team";
    }

    @Override
    public String permission() {
        return null;
    }

    @Override
    public String usage() {
        return "<create|setcolor|setspawn|join> <id> ...";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 2) {
            return false;
        }
        String action = args[0].toLowerCase();
        String requiredPermission = action.equals("join") ? JOIN_PERMISSION : ADMIN_PERMISSION;
        if (!sender.hasPermission(requiredPermission)) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to do that.");
            return true;
        }
        String id = args[1];
        return switch (action) {
            case "create" -> create(sender, id, args);
            case "setcolor" -> setColor(sender, id, args);
            case "setspawn" -> setSpawn(sender, id);
            case "join" -> join(sender, id, args);
            default -> false;
        };
    }

    private boolean create(CommandSender sender, String id, String[] args) {
        if (configManager.getTeams().containsKey(id)) {
            sender.sendMessage(ChatColor.RED + "Team '" + id + "' already exists.");
            return true;
        }
        String displayName = args.length >= 3 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : id;
        configManager.getTeams().put(id, new TeamConfig(id, displayName));
        configManager.saveTeams();
        teamManager.reload();
        sender.sendMessage(ChatColor.GREEN + "Created team '" + id + "'.");
        return true;
    }

    private boolean setColor(CommandSender sender, String id, String[] args) {
        if (args.length < 3) {
            return false;
        }
        TeamConfig team = configManager.getTeams().get(id);
        if (team == null) {
            sender.sendMessage(ChatColor.RED + "No such team '" + id + "'.");
            return true;
        }
        Material material = Material.matchMaterial(args[2]);
        if (material == null) {
            sender.sendMessage(ChatColor.RED + "Unknown material '" + args[2] + "'.");
            return true;
        }
        team.getColorBlocks().add(material);
        if (args.length >= 4) {
            NamedTextColor color = NamedTextColor.NAMES.value(args[3].toLowerCase(Locale.ROOT));
            if (color != null) {
                team.setColor(color);
            }
        }
        configManager.saveTeams();
        teamManager.reload();
        colorRegistry.reload();
        sender.sendMessage(ChatColor.GREEN + "Added color block " + material + " to team '" + id + "'.");
        return true;
    }

    private boolean setSpawn(CommandSender sender, String id) {
        TeamConfig team = configManager.getTeams().get(id);
        if (team == null) {
            sender.sendMessage(ChatColor.RED + "No such team '" + id + "'.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can set a spawn.");
            return true;
        }
        team.setSpawn(LocationConfig.fromBukkit(player.getLocation()));
        configManager.saveTeams();
        sender.sendMessage(ChatColor.GREEN + "Set spawn for team '" + id + "'.");
        return true;
    }

    private boolean join(CommandSender sender, String id, String[] args) {
        if (!configManager.getTeams().containsKey(id)) {
            sender.sendMessage(ChatColor.RED + "No such team '" + id + "'.");
            return true;
        }
        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player '" + args[2] + "' is not online.");
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(ChatColor.RED + "Console must specify a player.");
            return true;
        }
        teamManager.join(target.getUniqueId(), id);
        sender.sendMessage(ChatColor.GREEN + target.getName() + " joined team '" + id + "'.");
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return List.of("create", "setcolor", "setspawn", "join");
        }
        if (args.length == 2) {
            return List.copyOf(configManager.getTeams().keySet());
        }
        return List.of();
    }
}
