package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.config.ArenaConfig;
import org.empera.circle.config.LocationConfig;

import java.io.IOException;

public class ArenaEditMenu implements Menu {

    private final GuiServices services;
    private final String arenaName;

    public ArenaEditMenu(GuiServices services, String arenaName) {
        this.services = services;
        this.arenaName = arenaName;
    }

    private ArenaConfig arena() {
        return services.config().getArenas().get(arenaName);
    }

    @Override
    public Component title() {
        return Component.text("Arena: " + arenaName, NamedTextColor.GOLD);
    }

    @Override
    public int size() {
        return 27;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        ArenaConfig arena = arena();
        if (arena == null) {
            return;
        }
        inventory.setItem(0, MenuItems.back());
        inventory.setItem(10, MenuItems.of(Material.COMPASS,
                Component.text("Origin'i buraya ayarla", NamedTextColor.AQUA),
                Component.text(arena.getOrigin() == null ? "Henüz ayarlanmadı"
                        : "Ayarlı: " + describe(arena.getOrigin()), NamedTextColor.GRAY)));
        inventory.setItem(12, MenuItems.of(Material.PAPER,
                Component.text("Şema seç", NamedTextColor.AQUA),
                Component.text("Şu an: " + (arena.getSchematicFile() == null ? "yok" : arena.getSchematicFile()),
                        NamedTextColor.GRAY)));
        inventory.setItem(14, MenuItems.of(Material.PISTON,
                Component.text("Şemayı yapıştır (reset)", NamedTextColor.YELLOW),
                Component.text("Arenayı world'e yapıştırır", NamedTextColor.GRAY)));
        inventory.setItem(16, MenuItems.of(Material.SHIELD,
                Component.text("Border ayarla", NamedTextColor.AQUA),
                Component.text(arena.getBorder() == null ? "Henüz ayarlanmadı"
                                : String.format("%.0f -> %.0f blok", arena.getBorder().initialSize(), arena.getBorder().finalSize()),
                        NamedTextColor.GRAY),
                Component.text("Merkez: bulunduğun nokta olur", NamedTextColor.GRAY)));
        inventory.setItem(22, MenuItems.of(Material.BARRIER,
                Component.text("Arenayı sil", NamedTextColor.RED)));
    }

    private String describe(LocationConfig location) {
        return String.format("%.0f, %.0f, %.0f", location.x(), location.y(), location.z());
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        ArenaConfig arena = arena();
        if (arena == null) {
            manager.open(player, new ArenaListMenu(services));
            return;
        }
        switch (slot) {
            case 0 -> manager.open(player, new ArenaListMenu(services));
            case 10 -> {
                arena.setOrigin(LocationConfig.fromBukkit(player.getLocation()));
                services.config().saveArenas();
                player.sendMessage(Component.text("Origin ayarlandı.", NamedTextColor.GREEN));
                manager.refresh(player);
            }
            case 12 -> manager.open(player, new SchematicPickerMenu(services, arenaName));
            case 14 -> {
                try {
                    services.arenas().pasteArena(arena);
                    player.sendMessage(Component.text("Arena yapıştırıldı.", NamedTextColor.GREEN));
                } catch (IOException | IllegalStateException e) {
                    player.sendMessage(Component.text("Yapıştırma başarısız: " + e.getMessage(), NamedTextColor.RED));
                }
            }
            case 16 -> services.prompt().ask(player,
                    "Border ayarlarını yaz: <başlangıçÇap> <bitişÇap> <gecikmeSn> <süreSn> (örn: 200 20 60 300)",
                    input -> {
                        String[] parts = input.trim().split("\\s+");
                        if (parts.length < 4) {
                            player.sendMessage(Component.text("4 sayı gerekli, iptal edildi.", NamedTextColor.RED));
                            manager.open(player, this);
                            return;
                        }
                        try {
                            arena.setBorder(new ArenaConfig.BorderConfig(
                                    player.getLocation().getX(), player.getLocation().getZ(),
                                    Double.parseDouble(parts[0]), Double.parseDouble(parts[1]),
                                    Integer.parseInt(parts[2]), Integer.parseInt(parts[3])));
                            services.config().saveArenas();
                            player.sendMessage(Component.text("Border ayarlandı (merkez: bulunduğun nokta).", NamedTextColor.GREEN));
                        } catch (NumberFormatException e) {
                            player.sendMessage(Component.text("Sayılar okunamadı, iptal edildi.", NamedTextColor.RED));
                        }
                        manager.open(player, this);
                    });
            case 22 -> manager.open(player, new ConfirmMenu(
                    Component.text("'" + arenaName + "' arenası silinsin mi?", NamedTextColor.RED),
                    () -> {
                        services.config().getArenas().remove(arenaName);
                        services.config().saveArenas();
                        player.sendMessage(Component.text("Arena silindi.", NamedTextColor.YELLOW));
                    },
                    () -> new ArenaListMenu(services)));
            default -> {
            }
        }
    }
}
