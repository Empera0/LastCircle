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

public class MatchMenu implements Menu {

    private static final int STATUS_SLOT = 4;
    private static final int FIRST_ARENA_SLOT = 9;
    private static final int STOP_SLOT = 22;
    private static final int BACK_SLOT = 0;

    private final GuiServices services;

    public MatchMenu(GuiServices services) {
        this.services = services;
    }

    @Override
    public Component title() {
        return Component.text("Maç Kontrolü", NamedTextColor.GREEN);
    }

    @Override
    public int size() {
        return 27;
    }

    private List<ArenaConfig> readyArenas() {
        List<ArenaConfig> ready = new ArrayList<>();
        for (ArenaConfig arena : services.config().getArenas().values()) {
            if (arena.isReady()) {
                ready.add(arena);
            }
        }
        return ready;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        inventory.setItem(BACK_SLOT, MenuItems.back());
        inventory.setItem(STATUS_SLOT, MenuItems.of(Material.CLOCK,
                Component.text("Durum", NamedTextColor.GOLD),
                Component.text("Durum: " + services.game().getState(), NamedTextColor.GRAY),
                Component.text("Geçen süre: " + services.game().getElapsedSeconds() + "sn", NamedTextColor.GRAY),
                Component.text("Canlı takım: " + services.teams().countTeamsWithAlivePlayers(), NamedTextColor.GRAY)));
        List<ArenaConfig> arenas = readyArenas();
        for (int i = 0; i < arenas.size() && FIRST_ARENA_SLOT + i < STOP_SLOT - 1; i++) {
            inventory.setItem(FIRST_ARENA_SLOT + i, MenuItems.of(Material.EMERALD,
                    Component.text("Başlat: " + arenas.get(i).getName(), NamedTextColor.GREEN),
                    Component.text("Bu arenada maç başlatır", NamedTextColor.GRAY)));
        }
        inventory.setItem(STOP_SLOT, MenuItems.of(Material.REDSTONE_BLOCK,
                Component.text("Maçı durdur", NamedTextColor.RED)));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new MainMenu(services));
            return;
        }
        if (slot == STOP_SLOT) {
            services.game().stop();
            player.sendMessage(Component.text("Maç durduruldu.", NamedTextColor.YELLOW));
            manager.refresh(player);
            return;
        }
        List<ArenaConfig> arenas = readyArenas();
        int index = slot - FIRST_ARENA_SLOT;
        if (index >= 0 && index < arenas.size()) {
            String arenaName = arenas.get(index).getName();
            if (services.game().start(arenaName)) {
                player.sendMessage(Component.text("Maç '" + arenaName + "' arenasında başlatıldı.", NamedTextColor.GREEN));
                player.closeInventory();
            } else {
                player.sendMessage(Component.text("Maç başlatılamadı (devam eden maç veya eksik ayar).", NamedTextColor.RED));
            }
        }
    }
}
