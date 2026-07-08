package org.empera.circle.command;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.empera.circle.gui.GuiServices;
import org.empera.circle.gui.MainMenu;
import org.empera.circle.gui.MenuManager;

public class MenuCommand implements SubCommand {

    private final MenuManager menuManager;
    private final GuiServices services;

    public MenuCommand(MenuManager menuManager, GuiServices services) {
        this.menuManager = menuManager;
        this.services = services;
    }

    @Override
    public String name() {
        return "menu";
    }

    @Override
    public String permission() {
        return "lastcircle.menu";
    }

    @Override
    public String usage() {
        return "";
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can open the menu.");
            return true;
        }
        menuManager.open(player, new MainMenu(services));
        return true;
    }
}
