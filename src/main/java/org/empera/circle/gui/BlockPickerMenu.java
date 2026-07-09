package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.config.TeamConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BlockPickerMenu implements Menu {

    private static final int BACK_SLOT = 49;

    private static final String[] DYES = {
            "WHITE", "LIGHT_GRAY", "GRAY", "BLACK", "RED", "ORANGE", "YELLOW", "LIME",
            "GREEN", "CYAN", "LIGHT_BLUE", "BLUE", "PURPLE", "MAGENTA", "PINK", "BROWN"};

    private static final List<Material> BLOCKS = buildBlocks();

    private static List<Material> buildBlocks() {
        List<Material> blocks = new ArrayList<>();
        for (String suffix : new String[]{"_CONCRETE", "_WOOL", "_TERRACOTTA"}) {
            for (String dye : DYES) {
                Material material = Material.matchMaterial(dye + suffix);
                if (material != null) {
                    blocks.add(material);
                }
            }
        }
        return blocks;
    }

    private final GuiServices services;
    private final String teamId;

    public BlockPickerMenu(GuiServices services, String teamId) {
        this.services = services;
        this.teamId = teamId;
    }

    @Override
    public Component title() {
        return services.t("gui.team.block-title", Placeholder.unparsed("id", teamId));
    }

    @Override
    public int size() {
        return 54;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        TeamConfig team = services.config().getTeams().get(teamId);
        for (int i = 0; i < BLOCKS.size() && i < BACK_SLOT - 1; i++) {
            Material material = BLOCKS.get(i);
            boolean selected = team != null && team.getColorBlocks().contains(material);
            inventory.setItem(i, MenuItems.of(material,
                    Component.text(material.name().toLowerCase(Locale.ROOT),
                            selected ? NamedTextColor.GREEN : NamedTextColor.WHITE),
                    services.t(selected ? "gui.team.block-selected" : "gui.team.block-add")));
        }
        inventory.setItem(BACK_SLOT, MenuItems.back(services.messages()));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new TeamEditMenu(services, teamId));
            return;
        }
        if (slot < 0 || slot >= BLOCKS.size()) {
            return;
        }
        TeamConfig team = services.config().getTeams().get(teamId);
        if (team == null) {
            manager.open(player, new TeamListMenu(services));
            return;
        }
        Material material = BLOCKS.get(slot);
        if (!team.getColorBlocks().remove(material)) {
            team.getColorBlocks().add(material);
        }
        services.config().saveTeams();
        services.teams().reload();
        services.colorRegistry().reload();
        manager.refresh(player);
    }
}
