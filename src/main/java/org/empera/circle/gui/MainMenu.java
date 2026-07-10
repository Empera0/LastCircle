package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;

public class MainMenu implements Menu {

    private final GuiServices services;

    public MainMenu(GuiServices services) {
        this.services = services;
    }

    @Override
    public Component title() {
        return services.t("gui.main.title");
    }

    @Override
    public int size() {
        return 27;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        if (viewer.hasPermission("lastcircle.command.arena")) {
            inventory.setItem(10, MenuItems.of(Material.MAP,
                    services.t("gui.main.arenas"), services.t("gui.main.arenas-lore")));
        }
        if (viewer.hasPermission("lastcircle.command.team")) {
            inventory.setItem(12, MenuItems.of(Material.LEATHER_CHESTPLATE,
                    services.t("gui.main.teams"), services.t("gui.main.teams-lore")));
        }
        if (viewer.hasPermission("lastcircle.command.barrel")) {
            inventory.setItem(14, MenuItems.of(Material.BARREL,
                    services.t("gui.main.barrels"), services.t("gui.main.barrels-lore")));
        }
        if (viewer.hasPermission("lastcircle.command.match")) {
            inventory.setItem(16, MenuItems.of(Material.EMERALD,
                    services.t("gui.main.match"), services.t("gui.main.match-lore")));
        }
        if (viewer.hasPermission("lastcircle.command.kit")) {
            String active = services.kit().getActiveKit();
            inventory.setItem(20, MenuItems.of(Material.CHEST,
                    services.t("gui.main.kits"),
                    services.t("gui.main.kits-lore"),
                    active == null
                            ? services.t("gui.main.kits-none")
                            : services.t("gui.main.kits-active", Placeholder.unparsed("kit", active))));
        }
        if (viewer.hasPermission("lastcircle.command.lobby")) {
            inventory.setItem(24, MenuItems.of(Material.RED_BED,
                    services.t("gui.main.lobby"),
                    services.t("gui.main.lobby-lore"),
                    services.t(services.lobby().isSet() ? "gui.main.lobby-state-set" : "gui.main.lobby-state-unset")));
        }
        if (viewer.hasPermission("lastcircle.command.reload")) {
            inventory.setItem(22, MenuItems.of(Material.REPEATER,
                    services.t("gui.main.reload"),
                    services.t("gui.main.reload-lore")));
        }
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        switch (slot) {
            case 10 -> {
                if (player.hasPermission("lastcircle.command.arena")) {
                    manager.open(player, new ArenaListMenu(services));
                }
            }
            case 12 -> {
                if (player.hasPermission("lastcircle.command.team")) {
                    manager.open(player, new TeamListMenu(services));
                }
            }
            case 14 -> {
                if (player.hasPermission("lastcircle.command.barrel")) {
                    manager.open(player, new BarrelMenu(services));
                }
            }
            case 16 -> {
                if (player.hasPermission("lastcircle.command.match")) {
                    manager.open(player, new MatchMenu(services));
                }
            }
            case 20 -> {
                if (player.hasPermission("lastcircle.command.kit")) {
                    manager.open(player, new KitMenu(services));
                }
            }
            case 24 -> {
                if (player.hasPermission("lastcircle.command.lobby")) {
                    services.lobby().setLobby(player.getLocation());
                    player.sendMessage(services.t("lobby.set"));
                    manager.refresh(player);
                }
            }
            case 22 -> {
                if (player.hasPermission("lastcircle.command.reload")) {
                    services.reload().reloadAll();
                    player.sendMessage(services.t("reload.done"));
                    manager.refresh(player);
                }
            }
            default -> {
            }
        }
    }
}
