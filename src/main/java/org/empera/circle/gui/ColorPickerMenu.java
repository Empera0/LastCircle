package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.config.TeamConfig;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ColorPickerMenu implements Menu {

    private static final int BACK_SLOT = 18;

    /** The 16 Minecraft chat colors, each shown as the closest-looking wool/concrete block. */
    private static final Map<NamedTextColor, Material> COLOR_ICONS = new LinkedHashMap<>();

    static {
        COLOR_ICONS.put(NamedTextColor.WHITE, Material.WHITE_WOOL);
        COLOR_ICONS.put(NamedTextColor.GRAY, Material.LIGHT_GRAY_WOOL);
        COLOR_ICONS.put(NamedTextColor.DARK_GRAY, Material.GRAY_WOOL);
        COLOR_ICONS.put(NamedTextColor.BLACK, Material.BLACK_WOOL);
        COLOR_ICONS.put(NamedTextColor.RED, Material.RED_WOOL);
        COLOR_ICONS.put(NamedTextColor.DARK_RED, Material.RED_CONCRETE);
        COLOR_ICONS.put(NamedTextColor.GOLD, Material.ORANGE_WOOL);
        COLOR_ICONS.put(NamedTextColor.YELLOW, Material.YELLOW_WOOL);
        COLOR_ICONS.put(NamedTextColor.GREEN, Material.LIME_WOOL);
        COLOR_ICONS.put(NamedTextColor.DARK_GREEN, Material.GREEN_WOOL);
        COLOR_ICONS.put(NamedTextColor.AQUA, Material.LIGHT_BLUE_WOOL);
        COLOR_ICONS.put(NamedTextColor.DARK_AQUA, Material.CYAN_WOOL);
        COLOR_ICONS.put(NamedTextColor.BLUE, Material.BLUE_WOOL);
        COLOR_ICONS.put(NamedTextColor.DARK_BLUE, Material.BLUE_CONCRETE);
        COLOR_ICONS.put(NamedTextColor.LIGHT_PURPLE, Material.MAGENTA_WOOL);
        COLOR_ICONS.put(NamedTextColor.DARK_PURPLE, Material.PURPLE_WOOL);
    }

    private static final List<NamedTextColor> COLORS = List.copyOf(COLOR_ICONS.keySet());

    private final GuiServices services;
    private final String teamId;

    public ColorPickerMenu(GuiServices services, String teamId) {
        this.services = services;
        this.teamId = teamId;
    }

    @Override
    public Component title() {
        return services.t("gui.team.color-title", Placeholder.unparsed("id", teamId));
    }

    @Override
    public int size() {
        return 27;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        TeamConfig team = services.config().getTeams().get(teamId);
        for (int i = 0; i < COLORS.size(); i++) {
            NamedTextColor color = COLORS.get(i);
            boolean selected = team != null && team.getColor().equals(color);
            inventory.setItem(i, MenuItems.of(COLOR_ICONS.get(color),
                    Component.text(NamedTextColor.NAMES.keyOrThrow(color), color),
                    services.t(selected ? "gui.team.color-current" : "gui.click-select")));
        }
        inventory.setItem(BACK_SLOT, MenuItems.back(services.messages()));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new TeamEditMenu(services, teamId));
            return;
        }
        if (slot < 0 || slot >= COLORS.size()) {
            return;
        }
        TeamConfig team = services.config().getTeams().get(teamId);
        if (team != null) {
            NamedTextColor color = COLORS.get(slot);
            team.setColor(color);
            services.config().saveTeams();
            services.teams().reload();
            player.sendMessage(services.t("team.chat-color-set",
                    Placeholder.unparsed("team", team.getDisplayName()),
                    Placeholder.component("color",
                            Component.text(NamedTextColor.NAMES.keyOrThrow(color), color))));
        }
        manager.open(player, new TeamEditMenu(services, teamId));
    }
}
