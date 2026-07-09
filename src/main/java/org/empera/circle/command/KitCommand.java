package org.empera.circle.command;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.kit.KitService;

import java.util.List;

public class KitCommand implements SubCommand {

    private final KitService kitService;

    public KitCommand(KitService kitService) {
        this.kitService = kitService;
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
        return "<save <isim>|select <isim>|give [isim]|delete <isim>|list>";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            return false;
        }
        String action = args[0].toLowerCase();
        if (action.equals("list")) {
            String active = kitService.getActiveKit();
            if (kitService.getKitNames().isEmpty()) {
                sender.sendMessage(ChatColor.YELLOW + "Kayıtlı kit yok. Oluşturmak için: /circle kit save <isim>");
            } else {
                sender.sendMessage(ChatColor.GOLD + "Kitler: " + String.join(", ", kitService.getKitNames())
                        + ChatColor.GREEN + " (aktif: " + (active == null ? "yok" : active) + ")");
            }
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this.");
            return true;
        }
        switch (action) {
            case "save" -> {
                if (args.length < 2) {
                    return false;
                }
                kitService.saveKit(args[1], player);
                sender.sendMessage(ChatColor.GREEN + "Envanterin '" + args[1] + "' kiti olarak kaydedildi.");
                return true;
            }
            case "select" -> {
                if (args.length < 2) {
                    return false;
                }
                if (kitService.setActiveKit(args[1])) {
                    sender.sendMessage(ChatColor.GREEN + "Aktif kit: " + args[1]);
                } else {
                    sender.sendMessage(ChatColor.RED + "Böyle bir kit yok. Liste: /circle kit list");
                }
                return true;
            }
            case "give" -> {
                String kitName = args.length >= 2 ? args[1] : kitService.getActiveKit();
                if (kitName == null) {
                    sender.sendMessage(ChatColor.RED + "Aktif kit yok: /circle kit save <isim>");
                    return true;
                }
                player.getInventory().clear();
                if (kitService.applyKit(kitName, player)) {
                    sender.sendMessage(ChatColor.GREEN + "'" + kitName + "' kiti verildi.");
                } else {
                    sender.sendMessage(ChatColor.RED + "Böyle bir kit yok. Liste: /circle kit list");
                }
                return true;
            }
            case "delete" -> {
                if (args.length < 2) {
                    return false;
                }
                if (kitService.deleteKit(args[1])) {
                    sender.sendMessage(ChatColor.YELLOW + "'" + args[1] + "' kiti silindi.");
                } else {
                    sender.sendMessage(ChatColor.RED + "Böyle bir kit yok.");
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
