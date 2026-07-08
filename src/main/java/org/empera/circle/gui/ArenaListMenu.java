package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.config.ArenaConfig;

import java.util.ArrayList;
import java.util.List;

public class ArenaListMenu implements Menu {

    private static final int BACK_SLOT = 45;
    private static final int NEW_SLOT = 49;

    private final GuiServices services;

    public ArenaListMenu(GuiServices services) {
        this.services = services;
    }

    @Override
    public Component title() {
        return Component.text("Arenalar", NamedTextColor.GOLD);
    }

    @Override
    public int size() {
        return 54;
    }

    private List<ArenaConfig> arenas() {
        return new ArrayList<>(services.config().getArenas().values());
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        List<ArenaConfig> arenas = arenas();
        for (int i = 0; i < arenas.size() && i < BACK_SLOT; i++) {
            ArenaConfig arena = arenas.get(i);
            inventory.setItem(i, MenuItems.of(Material.MAP,
                    Component.text(arena.getName(), NamedTextColor.GOLD),
                    Component.text("Şema: " + (arena.getSchematicFile() == null ? "yok" : arena.getSchematicFile()), NamedTextColor.GRAY),
                    Component.text("Origin: " + (arena.getOrigin() == null ? "yok" : "ayarlı"), NamedTextColor.GRAY),
                    Component.text("Border: " + (arena.getBorder() == null ? "yok" : "ayarlı"), NamedTextColor.GRAY),
                    Component.text("Düzenlemek için tıkla", NamedTextColor.YELLOW)));
        }
        inventory.setItem(BACK_SLOT, MenuItems.back());
        inventory.setItem(NEW_SLOT, MenuItems.of(Material.LIME_CONCRETE,
                Component.text("Yeni Arena", NamedTextColor.GREEN),
                Component.text("Sohbetten isim girilir", NamedTextColor.GRAY)));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new MainMenu(services));
            return;
        }
        if (slot == NEW_SLOT) {
            services.prompt().ask(player, "Yeni arenanın adını yaz:", input -> {
                String name = input.split("\\s+")[0];
                if (services.config().getArenas().containsKey(name)) {
                    player.sendMessage(Component.text("'" + name + "' zaten var.", NamedTextColor.RED));
                    manager.open(player, this);
                    return;
                }
                services.config().getArenas().put(name, new ArenaConfig(name));
                services.config().saveArenas();
                player.sendMessage(Component.text("Arena '" + name + "' oluşturuldu.", NamedTextColor.GREEN));
                manager.open(player, new ArenaEditMenu(services, name));
            });
            return;
        }
        List<ArenaConfig> arenas = arenas();
        if (slot >= 0 && slot < arenas.size()) {
            manager.open(player, new ArenaEditMenu(services, arenas.get(slot).getName()));
        }
    }
}
