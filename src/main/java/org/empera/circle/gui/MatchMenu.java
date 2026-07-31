package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.config.ArenaConfig;

/**
 * Single-arena match control: only the configured active arena can be started here. Multiple
 * arenas/schematics can exist, but exactly one is active (set in the Arenas menu).
 */
public class MatchMenu implements Menu {

    private static final int STATUS_SLOT = 4;
    private static final int START_SLOT = 13;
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
        ArenaConfig active = services.config().getActiveArena();
        if (active != null && active.isReady()) {
            inventory.setItem(START_SLOT, MenuItems.of(Material.EMERALD,
                    services.t("gui.match.start", Placeholder.unparsed("arena", active.getName())),
                    services.t("gui.match.start-lore")));
        } else {
            inventory.setItem(START_SLOT, MenuItems.of(Material.BARRIER,
                    services.t("gui.match.no-active"),
                    services.t("gui.match.no-active-lore")));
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
        if (slot == START_SLOT) {
            ArenaConfig active = services.config().getActiveArena();
            if (active == null || !active.isReady()) {
                player.sendMessage(services.t("arena.no-active"));
                return;
            }
            if (services.game().start(active.getName())) {
                player.sendMessage(services.t("match.started", Placeholder.unparsed("arena", active.getName())));
                player.closeInventory();
            } else {
                player.sendMessage(services.t("match.start-failed", Placeholder.unparsed("arena", active.getName())));
            }
        }
    }
}
