package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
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
        return Component.text("Takım: " + teamId, NamedTextColor.AQUA);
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
        inventory.setItem(0, MenuItems.back());
        inventory.setItem(10, MenuItems.of(Material.RED_BED,
                Component.text("Spawn'ı buraya ayarla", NamedTextColor.AQUA),
                Component.text(team.getSpawn() == null ? "Henüz ayarlanmadı" : "Ayarlı", NamedTextColor.GRAY)));
        Material blockIcon = team.getColorBlocks().isEmpty()
                ? Material.WHITE_WOOL
                : team.getColorBlocks().iterator().next();
        inventory.setItem(12, MenuItems.of(blockIcon,
                Component.text("Renk bloğu seç", NamedTextColor.AQUA),
                Component.text("Seçili blok sayısı: " + team.getColorBlocks().size(), NamedTextColor.GRAY),
                Component.text("Tıkla: blok listesi açılır (ekle/çıkar)", NamedTextColor.GRAY)));
        inventory.setItem(14, MenuItems.of(Material.NAME_TAG,
                Component.text("Sohbet rengi seç", team.getColor()),
                Component.text("Sidebar ve mesajlardaki renk", NamedTextColor.GRAY)));
        inventory.setItem(16, MenuItems.of(Material.IRON_SWORD,
                Component.text("Takıma katıl", NamedTextColor.GREEN)));
        inventory.setItem(22, MenuItems.of(Material.BARRIER,
                Component.text("Takımı sil", NamedTextColor.RED)));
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
                player.sendMessage(Component.text("Spawn ayarlandı.", NamedTextColor.GREEN));
                manager.refresh(player);
            }
            case 12 -> manager.open(player, new BlockPickerMenu(services, teamId));
            case 14 -> manager.open(player, new ColorPickerMenu(services, teamId));
            case 16 -> {
                services.teams().join(player.getUniqueId(), teamId);
                player.sendMessage(Component.text("'" + team.getDisplayName() + "' takımına katıldın.", team.getColor()));
            }
            case 22 -> manager.open(player, new ConfirmMenu(
                    Component.text("'" + teamId + "' takımı silinsin mi?", NamedTextColor.RED),
                    () -> {
                        services.config().getTeams().remove(teamId);
                        services.config().saveTeams();
                        services.teams().reload();
                        services.colorRegistry().reload();
                        player.sendMessage(Component.text("Takım silindi.", NamedTextColor.YELLOW));
                    },
                    () -> new TeamListMenu(services)));
            default -> {
            }
        }
    }
}
