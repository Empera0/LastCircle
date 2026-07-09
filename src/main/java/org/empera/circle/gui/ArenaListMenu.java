package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
        return services.t("gui.arena.list-title");
    }

    @Override
    public int size() {
        return 54;
    }

    private List<ArenaConfig> arenas() {
        return new ArrayList<>(services.config().getArenas().values());
    }

    private String setOrNone(boolean set) {
        return services.messages().raw(set ? "gui.set" : "gui.none");
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        List<ArenaConfig> arenas = arenas();
        for (int i = 0; i < arenas.size() && i < BACK_SLOT; i++) {
            ArenaConfig arena = arenas.get(i);
            inventory.setItem(i, MenuItems.of(Material.MAP,
                    Component.text(arena.getName(), NamedTextColor.GOLD),
                    services.t("gui.arena.lore-schematic", Placeholder.unparsed("value",
                            arena.getSchematicFile() == null ? setOrNone(false) : arena.getSchematicFile())),
                    services.t("gui.arena.lore-origin", Placeholder.unparsed("value", setOrNone(arena.getOrigin() != null))),
                    services.t("gui.arena.lore-border", Placeholder.unparsed("value", setOrNone(arena.getBorder() != null))),
                    services.t("gui.click-edit")));
        }
        inventory.setItem(BACK_SLOT, MenuItems.back(services.messages()));
        inventory.setItem(NEW_SLOT, MenuItems.of(Material.LIME_CONCRETE,
                services.t("gui.arena.new"), services.t("gui.arena.new-lore")));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new MainMenu(services));
            return;
        }
        if (slot == NEW_SLOT) {
            services.prompt().ask(player, "gui.arena.prompt-name", input -> {
                String name = input.split("\\s+")[0];
                if (services.config().getArenas().containsKey(name)) {
                    player.sendMessage(services.t("arena.exists", Placeholder.unparsed("name", name)));
                    manager.open(player, this);
                    return;
                }
                services.config().getArenas().put(name, new ArenaConfig(name));
                services.config().saveArenas();
                player.sendMessage(services.t("arena.created", Placeholder.unparsed("name", name)));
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
