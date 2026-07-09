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
        return "<save|give>";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (args.length < 1) {
            return false;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this.");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "save" -> {
                kitService.saveFrom(player);
                sender.sendMessage(ChatColor.GREEN + "Envanterin başlangıç kiti olarak kaydedildi.");
                return true;
            }
            case "give" -> {
                if (!kitService.exists()) {
                    sender.sendMessage(ChatColor.RED + "Kayıtlı kit yok: /circle kit save");
                    return true;
                }
                kitService.apply(player);
                sender.sendMessage(ChatColor.GREEN + "Kit verildi.");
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
            return List.of("save", "give");
        }
        return List.of();
    }
}
