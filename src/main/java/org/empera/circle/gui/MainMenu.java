package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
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
        return Component.text("LastCircle", NamedTextColor.GOLD, TextDecoration.BOLD);
    }

    @Override
    public int size() {
        return 27;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        if (viewer.hasPermission("lastcircle.command.arena")) {
            inventory.setItem(10, MenuItems.of(Material.MAP,
                    Component.text("Arenalar", NamedTextColor.GOLD),
                    Component.text("Arena oluştur/düzenle/yapıştır", NamedTextColor.GRAY)));
        }
        if (viewer.hasPermission("lastcircle.command.team")) {
            inventory.setItem(12, MenuItems.of(Material.LEATHER_CHESTPLATE,
                    Component.text("Takımlar", NamedTextColor.AQUA),
                    Component.text("Takım oluştur, renk ve spawn ayarla", NamedTextColor.GRAY)));
        }
        if (viewer.hasPermission("lastcircle.command.barrel")) {
            inventory.setItem(14, MenuItems.of(Material.BARREL,
                    Component.text("Variller", NamedTextColor.YELLOW),
                    Component.text("Loot varili konumlarını yönet", NamedTextColor.GRAY)));
        }
        if (viewer.hasPermission("lastcircle.command.match")) {
            inventory.setItem(16, MenuItems.of(Material.EMERALD,
                    Component.text("Maç", NamedTextColor.GREEN),
                    Component.text("Maçı başlat/durdur", NamedTextColor.GRAY)));
        }
        if (viewer.hasPermission("lastcircle.command.kit")) {
            inventory.setItem(20, MenuItems.of(Material.CHEST,
                    Component.text("Başlangıç Kiti", NamedTextColor.LIGHT_PURPLE),
                    Component.text("Şu anki envanterini kit olarak kaydeder", NamedTextColor.GRAY),
                    Component.text(services.kit().exists() ? "✔ kayıtlı kit var" : "Henüz kit yok", NamedTextColor.GRAY)));
        }
        if (viewer.hasPermission("lastcircle.command.lobby")) {
            inventory.setItem(24, MenuItems.of(Material.RED_BED,
                    Component.text("Lobi", NamedTextColor.AQUA),
                    Component.text("Bulunduğun noktayı lobi yapar", NamedTextColor.GRAY),
                    Component.text(services.lobby().isSet() ? "✔ lobi ayarlı" : "Henüz ayarlanmadı", NamedTextColor.GRAY)));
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
                    services.kit().saveFrom(player);
                    player.sendMessage(Component.text("Envanterin başlangıç kiti olarak kaydedildi.", NamedTextColor.GREEN));
                    manager.refresh(player);
                }
            }
            case 24 -> {
                if (player.hasPermission("lastcircle.command.lobby")) {
                    services.lobby().setLobby(player.getLocation());
                    player.sendMessage(Component.text("Lobi konumu ayarlandı.", NamedTextColor.GREEN));
                    manager.refresh(player);
                }
            }
            default -> {
            }
        }
    }
}
