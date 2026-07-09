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

public class TeamListMenu implements Menu {

    private static final int BACK_SLOT = 45;
    private static final int NEW_SLOT = 49;

    private final GuiServices services;

    public TeamListMenu(GuiServices services) {
        this.services = services;
    }

    @Override
    public Component title() {
        return services.t("gui.team.list-title");
    }

    @Override
    public int size() {
        return 54;
    }

    private List<TeamConfig> teams() {
        return new ArrayList<>(services.config().getTeams().values());
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        List<TeamConfig> teams = teams();
        for (int i = 0; i < teams.size() && i < BACK_SLOT; i++) {
            TeamConfig team = teams.get(i);
            ItemStack icon = MenuItems.of(Material.LEATHER_CHESTPLATE,
                    Component.text(team.getDisplayName(), team.getColor()),
                    services.t("gui.team.item-id", Placeholder.unparsed("id", team.getId())),
                    services.t("gui.team.item-info",
                            Placeholder.unparsed("blocks", String.valueOf(team.getColorBlocks().size())),
                            Placeholder.unparsed("spawn",
                                    services.messages().raw(team.getSpawn() == null ? "gui.none" : "gui.set"))),
                    services.t("gui.click-edit"));
            if (icon.getItemMeta() instanceof LeatherArmorMeta leatherMeta) {
                leatherMeta.setColor(Color.fromRGB(team.getColor().value()));
                icon.setItemMeta(leatherMeta);
            }
            inventory.setItem(i, icon);
        }
        inventory.setItem(BACK_SLOT, MenuItems.back(services.messages()));
        inventory.setItem(NEW_SLOT, MenuItems.of(Material.LIME_CONCRETE,
                services.t("gui.team.new"), services.t("gui.team.new-lore")));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new MainMenu(services));
            return;
        }
        if (slot == NEW_SLOT) {
            services.prompt().ask(player, "gui.team.prompt-new", input -> {
                String[] parts = input.trim().split("\\s+", 2);
                String id = parts[0];
                if (services.config().getTeams().containsKey(id)) {
                    player.sendMessage(services.t("team.exists", Placeholder.unparsed("id", id)));
                    manager.open(player, this);
                    return;
                }
                String displayName = parts.length > 1 ? parts[1] : id;
                services.config().getTeams().put(id, new TeamConfig(id, displayName));
                services.config().saveTeams();
                services.teams().reload();
                player.sendMessage(services.t("team.created", Placeholder.unparsed("team", displayName)));
                manager.open(player, new TeamEditMenu(services, id));
            });
            return;
        }
        List<TeamConfig> teams = teams();
        if (slot >= 0 && slot < teams.size()) {
            manager.open(player, new TeamEditMenu(services, teams.get(slot).getId()));
        }
    }
}
