package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
        return services.t("gui.match.title");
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
        inventory.setItem(BACK_SLOT, MenuItems.back(services.messages()));
        inventory.setItem(STATUS_SLOT, MenuItems.of(Material.CLOCK,
                services.t("gui.match.status"),
                services.t("gui.match.status-state",
                        Placeholder.unparsed("state", services.game().getState().name())),
                services.t("gui.match.status-elapsed",
                        Placeholder.unparsed("seconds", String.valueOf(services.game().getElapsedSeconds()))),
                services.t("gui.match.status-teams",
                        Placeholder.unparsed("count", String.valueOf(services.teams().countTeamsWithAlivePlayers())))));
        List<ArenaConfig> arenas = readyArenas();
        for (int i = 0; i < arenas.size() && FIRST_ARENA_SLOT + i < STOP_SLOT - 1; i++) {
            inventory.setItem(FIRST_ARENA_SLOT + i, MenuItems.of(Material.EMERALD,
                    services.t("gui.match.start", Placeholder.unparsed("arena", arenas.get(i).getName())),
                    services.t("gui.match.start-lore")));
        }
        inventory.setItem(STOP_SLOT, MenuItems.of(Material.REDSTONE_BLOCK, services.t("gui.match.stop")));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new MainMenu(services));
            return;
        }
        if (slot == STOP_SLOT) {
            services.game().stop();
            player.sendMessage(services.t("match.stopped"));
            manager.refresh(player);
            return;
        }
        List<ArenaConfig> arenas = readyArenas();
        int index = slot - FIRST_ARENA_SLOT;
        if (index >= 0 && index < arenas.size()) {
            String arenaName = arenas.get(index).getName();
            if (services.game().start(arenaName)) {
                player.sendMessage(services.t("match.started", Placeholder.unparsed("arena", arenaName)));
                player.closeInventory();
            } else {
                player.sendMessage(services.t("match.start-failed", Placeholder.unparsed("arena", arenaName)));
            }
        }
    }
}
