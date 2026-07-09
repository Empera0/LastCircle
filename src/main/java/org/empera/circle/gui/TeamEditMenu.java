package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.config.LocationConfig;
import org.empera.circle.config.TeamConfig;

public class TeamEditMenu implements Menu {

    private final GuiServices services;
    private final String teamId;

    public TeamEditMenu(GuiServices services, String teamId) {
        this.services = services;
        this.teamId = teamId;
    }

    private TeamConfig team() {
        return services.config().getTeams().get(teamId);
    }

    @Override
    public Component title() {
        return services.t("gui.team.edit-title", Placeholder.unparsed("id", teamId));
    }

    @Override
    public int size() {
        return 27;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        TeamConfig team = team();
        if (team == null) {
            return;
        }
        inventory.setItem(0, MenuItems.back(services.messages()));
        inventory.setItem(10, MenuItems.of(Material.RED_BED,
                services.t("gui.team.set-spawn"),
                services.t(team.getSpawn() == null ? "gui.team.spawn-state-unset" : "gui.team.spawn-state-set")));
        Material blockIcon = team.getColorBlocks().isEmpty()
                ? Material.WHITE_WOOL
                : team.getColorBlocks().iterator().next();
        inventory.setItem(12, MenuItems.of(blockIcon,
                services.t("gui.team.pick-block"),
                services.t("gui.team.pick-block-lore",
                        Placeholder.unparsed("count", String.valueOf(team.getColorBlocks().size()))),
                services.t("gui.team.pick-block-hint")));
        inventory.setItem(14, MenuItems.of(Material.NAME_TAG,
                services.t("gui.team.pick-color").color(team.getColor()),
                services.t("gui.team.pick-color-lore")));
        inventory.setItem(16, MenuItems.of(Material.IRON_SWORD, services.t("gui.team.join")));
        inventory.setItem(22, MenuItems.of(Material.BARRIER, services.t("gui.team.delete")));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        TeamConfig team = team();
        if (team == null) {
            manager.open(player, new TeamListMenu(services));
            return;
        }
        switch (slot) {
            case 0 -> manager.open(player, new TeamListMenu(services));
            case 10 -> {
                team.setSpawn(LocationConfig.fromBukkit(player.getLocation()));
                services.config().saveTeams();
                player.sendMessage(services.t("team.spawn-set", Placeholder.unparsed("id", teamId)));
                manager.refresh(player);
            }
            case 12 -> manager.open(player, new BlockPickerMenu(services, teamId));
            case 14 -> manager.open(player, new ColorPickerMenu(services, teamId));
            case 16 -> {
                services.teams().join(player.getUniqueId(), teamId);
                player.sendMessage(services.t("team.joined",
                        Placeholder.unparsed("player", player.getName()),
                        Placeholder.component("team", Component.text(team.getDisplayName(), team.getColor()))));
            }
            case 22 -> manager.open(player, new ConfirmMenu(services.messages(),
                    services.t("gui.team.confirm-delete", Placeholder.unparsed("id", teamId)),
                    () -> {
                        services.config().getTeams().remove(teamId);
                        services.config().saveTeams();
                        services.teams().reload();
                        services.colorRegistry().reload();
                        player.sendMessage(services.t("team.deleted", Placeholder.unparsed("id", teamId)));
                    },
                    () -> new TeamListMenu(services)));
            default -> {
            }
        }
    }
}
