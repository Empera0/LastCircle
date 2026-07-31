package org.empera.circle.command;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.LocationConfig;
import org.empera.circle.config.TeamConfig;
import org.empera.circle.i18n.Messages;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TeamCommands implements SubCommand {

    private static final String ADMIN_PERMISSION = "lastcircle.command.team";
    private static final String JOIN_PERMISSION = "lastcircle.command.join";

    // The 16 named chat colors Minecraft supports - listed here so players can pick a valid
    // color by name (via /circle team colors or tab-complete) instead of guessing/typing one.
    private static final List<NamedTextColor> SELECTABLE_COLORS = List.of(
            NamedTextColor.BLACK, NamedTextColor.DARK_BLUE, NamedTextColor.DARK_GREEN, NamedTextColor.DARK_AQUA,
            NamedTextColor.DARK_RED, NamedTextColor.DARK_PURPLE, NamedTextColor.GOLD, NamedTextColor.GRAY,
            NamedTextColor.DARK_GRAY, NamedTextColor.BLUE, NamedTextColor.GREEN, NamedTextColor.AQUA,
            NamedTextColor.RED, NamedTextColor.LIGHT_PURPLE, NamedTextColor.YELLOW, NamedTextColor.WHITE);

    private static final List<String> SELECTABLE_COLOR_NAMES = SELECTABLE_COLORS.stream()
            .map(NamedTextColor.NAMES::keyOrThrow)
            .toList();

    /**
     * Maps a Minecraft dye-color name prefix (as used in wool/concrete/terracotta material
     * names) to the closest chat color, so team display color defaults to matching the block
     * color instead of always falling back to white.
     */
    private static final Map<String, NamedTextColor> DYE_COLOR_PREFIXES = new LinkedHashMap<>();

    static {
        DYE_COLOR_PREFIXES.put("LIGHT_BLUE", NamedTextColor.AQUA);
        DYE_COLOR_PREFIXES.put("LIGHT_GRAY", NamedTextColor.GRAY);
        DYE_COLOR_PREFIXES.put("WHITE", NamedTextColor.WHITE);
        DYE_COLOR_PREFIXES.put("ORANGE", NamedTextColor.GOLD);
        DYE_COLOR_PREFIXES.put("MAGENTA", NamedTextColor.LIGHT_PURPLE);
        DYE_COLOR_PREFIXES.put("YELLOW", NamedTextColor.YELLOW);
        DYE_COLOR_PREFIXES.put("LIME", NamedTextColor.GREEN);
        DYE_COLOR_PREFIXES.put("PINK", NamedTextColor.LIGHT_PURPLE);
        DYE_COLOR_PREFIXES.put("GRAY", NamedTextColor.GRAY);
        DYE_COLOR_PREFIXES.put("CYAN", NamedTextColor.DARK_AQUA);
        DYE_COLOR_PREFIXES.put("PURPLE", NamedTextColor.DARK_PURPLE);
        DYE_COLOR_PREFIXES.put("BLUE", NamedTextColor.BLUE);
        DYE_COLOR_PREFIXES.put("BROWN", NamedTextColor.DARK_RED);
        DYE_COLOR_PREFIXES.put("GREEN", NamedTextColor.DARK_GREEN);
        DYE_COLOR_PREFIXES.put("RED", NamedTextColor.RED);
        DYE_COLOR_PREFIXES.put("BLACK", NamedTextColor.BLACK);
    }

    private final ConfigManager configManager;
    private final TeamManager teamManager;
    private final TeamColorRegistry colorRegistry;
    private final Messages messages;
    private final org.empera.circle.game.GameManager gameManager;

    public TeamCommands(ConfigManager configManager, TeamManager teamManager,
                        TeamColorRegistry colorRegistry, Messages messages,
                        org.empera.circle.game.GameManager gameManager) {
        this.configManager = configManager;
        this.teamManager = teamManager;
        this.colorRegistry = colorRegistry;
        this.messages = messages;
        this.gameManager = gameManager;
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
        return "<create|setcolor|setchatcolor|setspawn|join|colors> <id> ...";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            return false;
        }
        String action = args[0].toLowerCase();
        if (action.equals("colors")) {
            return listColors(sender);
        }
        if (args.length < 2) {
            return false;
        }
        String requiredPermission = action.equals("join") ? JOIN_PERMISSION : ADMIN_PERMISSION;
        if (!sender.hasPermission(requiredPermission)) {
            sender.sendMessage(messages.msg("general.no-permission"));
            return true;
        }
        String id = args[1];
        return switch (action) {
            case "create" -> create(sender, id, args);
            case "setcolor" -> setColor(sender, id, args);
            case "setchatcolor" -> setChatColor(sender, id, args);
            case "setspawn" -> setSpawn(sender, id);
            case "join" -> join(sender, id, args);
            default -> false;
        };
    }

    private boolean setChatColor(CommandSender sender, String id, String[] args) {
        if (args.length < 3) {
            return false;
        }
        TeamConfig team = configManager.getTeams().get(id);
        if (team == null) {
            sender.sendMessage(messages.msg("team.not-found", Placeholder.unparsed("id", id)));
            return true;
        }
        NamedTextColor color = NamedTextColor.NAMES.value(args[2].toLowerCase(Locale.ROOT));
        if (color == null) {
            sender.sendMessage(messages.msg("team.unknown-color", Placeholder.unparsed("color", args[2])));
            return true;
        }
        team.setColor(color);
        configManager.saveTeams();
        teamManager.reload();
        sender.sendMessage(messages.msg("team.chat-color-set",
                Placeholder.unparsed("team", team.getDisplayName()),
                Placeholder.component("color", Component.text(args[2].toLowerCase(Locale.ROOT), color))));
        return true;
    }

    private boolean listColors(CommandSender sender) {
        Component colors = Component.empty();
        for (int i = 0; i < SELECTABLE_COLORS.size(); i++) {
            colors = colors.append(Component.text(SELECTABLE_COLOR_NAMES.get(i), SELECTABLE_COLORS.get(i)));
            if (i < SELECTABLE_COLORS.size() - 1) {
                colors = colors.append(Component.text(", ", NamedTextColor.GRAY));
            }
        }
        sender.sendMessage(messages.msg("team.colors-header", Placeholder.component("colors", colors)));
        return true;
    }

    private boolean create(CommandSender sender, String id, String[] args) {
        if (configManager.getTeams().containsKey(id)) {
            sender.sendMessage(messages.msg("team.exists", Placeholder.unparsed("id", id)));
            return true;
        }
        String displayName = args.length >= 3 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : id;
        configManager.getTeams().put(id, new TeamConfig(id, displayName));
        configManager.saveTeams();
        teamManager.reload();
        sender.sendMessage(messages.msg("team.created", Placeholder.unparsed("team", id)));
        return true;
    }

    private boolean setColor(CommandSender sender, String id, String[] args) {
        if (args.length < 3) {
            return false;
        }
        TeamConfig team = configManager.getTeams().get(id);
        if (team == null) {
            sender.sendMessage(messages.msg("team.not-found", Placeholder.unparsed("id", id)));
            return true;
        }
        Material material = Material.matchMaterial(args[2]);
        if (material == null) {
            sender.sendMessage(messages.msg("team.unknown-material", Placeholder.unparsed("material", args[2])));
            return true;
        }
        team.getColorBlocks().add(material);
        NamedTextColor explicitColor = args.length >= 4
                ? NamedTextColor.NAMES.value(args[3].toLowerCase(Locale.ROOT))
                : null;
        NamedTextColor color = explicitColor != null ? explicitColor : inferColor(material);
        if (color != null) {
            team.setColor(color);
        }
        configManager.saveTeams();
        teamManager.reload();
        colorRegistry.reload();
        sender.sendMessage(messages.msg("team.block-added",
                Placeholder.unparsed("material", material.name()), Placeholder.unparsed("id", id)));
        return true;
    }

    private NamedTextColor inferColor(Material material) {
        for (Map.Entry<String, NamedTextColor> entry : DYE_COLOR_PREFIXES.entrySet()) {
            if (material.name().startsWith(entry.getKey() + "_")) {
                return entry.getValue();
            }
        }
        return null;
    }

    private boolean setSpawn(CommandSender sender, String id) {
        TeamConfig team = configManager.getTeams().get(id);
        if (team == null) {
            sender.sendMessage(messages.msg("team.not-found", Placeholder.unparsed("id", id)));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.msg("general.players-only"));
            return true;
        }
        team.setSpawn(LocationConfig.fromBukkit(player.getLocation()));
        configManager.saveTeams();
        sender.sendMessage(messages.msg("team.spawn-set", Placeholder.unparsed("id", id)));
        return true;
    }

    private boolean join(CommandSender sender, String id, String[] args) {
        org.empera.circle.game.GameState state = gameManager.getState();
        if (state != org.empera.circle.game.GameState.WAITING
                && state != org.empera.circle.game.GameState.ENDED) {
            sender.sendMessage(messages.msg("team.join-locked"));
            return true;
        }
        TeamConfig team = configManager.getTeams().get(id);
        if (team == null) {
            sender.sendMessage(messages.msg("team.not-found", Placeholder.unparsed("id", id)));
            return true;
        }
        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage(messages.msg("team.player-not-online", Placeholder.unparsed("player", args[2])));
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(messages.msg("team.console-specify-player"));
            return true;
        }
        switch (teamManager.canJoin(target.getUniqueId(), id, configManager.getMaxTeamSize())) {
            case TEAM_FULL -> {
                sender.sendMessage(messages.msg("team.join-full"));
                return true;
            }
            case UNBALANCED -> {
                sender.sendMessage(messages.msg("team.join-unbalanced"));
                return true;
            }
            default -> {
            }
        }
        teamManager.join(target.getUniqueId(), id);
        sender.sendMessage(messages.msg("team.joined",
                Placeholder.unparsed("player", target.getName()),
                Placeholder.component("team", Component.text(team.getDisplayName(), team.getColor()))));
        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return List.of("create", "setcolor", "setchatcolor", "setspawn", "join", "colors");
        }
        if (args.length == 2) {
            return List.copyOf(configManager.getTeams().keySet());
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("setchatcolor")) {
            return SELECTABLE_COLOR_NAMES;
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("setcolor")) {
            return SELECTABLE_COLOR_NAMES;
        }
        return List.of();
    }
}
