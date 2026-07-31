package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.empera.circle.config.TeamConfig;

import java.util.ArrayList;
import java.util.List;

/** Player-facing team picker opened by the lobby compass - join only, no admin actions. */
public class TeamSelectMenu implements Menu {

    private final GuiServices services;

    public TeamSelectMenu(GuiServices services) {
        this.services = services;
    }

    @Override
    public Component title() {
        return services.t("team-select.title");
    }

    @Override
    public int size() {
        return 27;
    }

    private List<TeamConfig> teams() {
        return new ArrayList<>(services.config().getTeams().values());
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        List<TeamConfig> teams = teams();
        boolean isMember;
        for (int i = 0; i < teams.size() && i < 27; i++) {
            TeamConfig team = teams.get(i);
            isMember = services.teams().getTeam(viewer.getUniqueId())
                    .map(current -> current.getId().equals(team.getId()))
                    .orElse(false);
            int online = services.teams().getTeam(team.getId())
                    .map(t -> t.getOnlineMemberCount())
                    .orElse(0);
            ItemStack icon = MenuItems.of(Material.LEATHER_CHESTPLATE,
                    Component.text(team.getDisplayName(), team.getColor()),
                    services.t("team-select.members", Placeholder.unparsed("count", String.valueOf(online))),
                    services.t(isMember ? "team-select.current" : "team-select.join"));
            if (icon.getItemMeta() instanceof LeatherArmorMeta leatherMeta) {
                leatherMeta.setColor(Color.fromRGB(team.getColor().value()));
                icon.setItemMeta(leatherMeta);
            }
            inventory.setItem(i, icon);
        }
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        List<TeamConfig> teams = teams();
        if (slot < 0 || slot >= teams.size()) {
            return;
        }
        org.empera.circle.game.GameState state = services.game().getState();
        if (state != org.empera.circle.game.GameState.WAITING
                && state != org.empera.circle.game.GameState.ENDED) {
            player.sendMessage(services.t("team.join-locked"));
            player.closeInventory();
            return;
        }
        TeamConfig team = teams.get(slot);
        switch (services.teams().canJoin(player.getUniqueId(), team.getId(), services.config().getMaxTeamSize())) {
            case TEAM_FULL -> {
                player.sendMessage(services.t("team.join-full"));
                return;
            }
            case UNBALANCED -> {
                player.sendMessage(services.t("team.join-unbalanced"));
                return;
            }
            default -> {
            }
        }
        services.teams().join(player.getUniqueId(), team.getId());
        player.sendMessage(services.t("team.joined",
                Placeholder.unparsed("player", player.getName()),
                Placeholder.component("team", Component.text(team.getDisplayName(), team.getColor()))));
        manager.refresh(player);
    }
}
