package org.empera.circle.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.i18n.Messages;
import org.empera.circle.kit.KitService;

import java.util.List;

public class KitCommand implements SubCommand {

    private final KitService kitService;
    private final Messages messages;

    public KitCommand(KitService kitService, Messages messages) {
        this.kitService = kitService;
        this.messages = messages;
    }

    @Override
    public String name() {
        return "kit";
    }

    @Override
    public String permission() {
        return "lastcircle.command.kit";
    }

    @Override
    public String usage() {
        return "<save <name>|select <name>|give [name]|delete <name>|list>";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            return false;
        }
        String action = args[0].toLowerCase();
        if (action.equals("list")) {
            if (kitService.getKitNames().isEmpty()) {
                sender.sendMessage(messages.msg("kit.list-empty"));
            } else {
                String active = kitService.getActiveKit();
                sender.sendMessage(messages.msg("kit.list",
                        Placeholder.unparsed("kits", String.join(", ", kitService.getKitNames())),
                        Placeholder.unparsed("active", active == null ? "-" : active)));
            }
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.msg("general.players-only"));
            return true;
        }
        switch (action) {
            case "save" -> {
                if (args.length < 2) {
                    return false;
                }
                kitService.saveKit(args[1], player);
                sender.sendMessage(messages.msg("kit.saved", Placeholder.unparsed("name", args[1])));
                return true;
            }
            case "select" -> {
                if (args.length < 2) {
                    return false;
                }
                if (kitService.setActiveKit(args[1])) {
                    sender.sendMessage(messages.msg("kit.selected", Placeholder.unparsed("name", args[1])));
                } else {
                    sender.sendMessage(messages.msg("kit.not-found"));
                }
                return true;
            }
            case "give" -> {
                String kitName = args.length >= 2 ? args[1] : kitService.getActiveKit();
                if (kitName == null) {
                    sender.sendMessage(messages.msg("kit.none-active"));
                    return true;
                }
                player.getInventory().clear();
                if (kitService.applyKit(kitName, player)) {
                    sender.sendMessage(messages.msg("kit.given", Placeholder.unparsed("name", kitName)));
                } else {
                    sender.sendMessage(messages.msg("kit.not-found"));
                }
                return true;
            }
            case "delete" -> {
                if (args.length < 2) {
                    return false;
                }
                if (kitService.deleteKit(args[1])) {
                    sender.sendMessage(messages.msg("kit.deleted", Placeholder.unparsed("name", args[1])));
                } else {
                    sender.sendMessage(messages.msg("kit.not-found"));
                }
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
            return List.of("save", "select", "give", "delete", "list");
        }
        if (args.length == 2 && !args[0].equalsIgnoreCase("save")) {
            return List.copyOf(kitService.getKitNames());
        }
        return List.of();
    }
}
