package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.config.ArenaConfig;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SchematicPickerMenu implements Menu {

    private static final int BACK_SLOT = 45;

    private final GuiServices services;
    private final String arenaName;

    public SchematicPickerMenu(GuiServices services, String arenaName) {
        this.services = services;
        this.arenaName = arenaName;
    }

    @Override
    public Component title() {
        return services.t("gui.arena.schematic-title", Placeholder.unparsed("name", arenaName));
    }

    @Override
    public int size() {
        return 54;
    }

    private List<String> schematicFiles() {
        File dir = new File(services.plugin().getDataFolder(), "schematics");
        File[] files = dir.listFiles((d, name) ->
                name.endsWith(".schem") || name.endsWith(".schematic"));
        if (files == null) {
            return List.of();
        }
        return new ArrayList<>(Arrays.stream(files).map(File::getName).sorted().toList());
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        List<String> files = schematicFiles();
        if (files.isEmpty()) {
            inventory.setItem(22, MenuItems.of(Material.BARRIER,
                    services.t("gui.arena.schematic-none"),
                    services.t("gui.arena.schematic-none-lore")));
        }
        for (int i = 0; i < files.size() && i < BACK_SLOT; i++) {
            inventory.setItem(i, MenuItems.of(Material.PAPER,
                    Component.text(files.get(i), NamedTextColor.AQUA),
                    services.t("gui.click-select")));
        }
        inventory.setItem(BACK_SLOT, MenuItems.back(services.messages()));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new ArenaEditMenu(services, arenaName));
            return;
        }
        List<String> files = schematicFiles();
        if (slot < 0 || slot >= files.size()) {
            return;
        }
        ArenaConfig arena = services.config().getArenas().get(arenaName);
        if (arena != null) {
            arena.setSchematicFile(files.get(slot));
            services.config().saveArenas();
            player.sendMessage(services.t("gui.arena.schematic-selected",
                    Placeholder.unparsed("file", files.get(slot))));
        }
        manager.open(player, new ArenaEditMenu(services, arenaName));
    }
}
