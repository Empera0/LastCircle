package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.config.LocationConfig;

import java.util.List;

public class BarrelMenu implements Menu {

    private static final int BACK_SLOT = 45;
    private static final int ADD_SLOT = 49;

    private final GuiServices services;

    public BarrelMenu(GuiServices services) {
        this.services = services;
    }

    @Override
    public Component title() {
        return services.t("gui.barrel.title");
    }

    @Override
    public int size() {
        return 54;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        List<LocationConfig> barrels = services.config().getBarrels();
        for (int i = 0; i < barrels.size() && i < BACK_SLOT; i++) {
            LocationConfig location = barrels.get(i);
            inventory.setItem(i, MenuItems.of(Material.BARREL,
                    services.t("gui.barrel.item", Placeholder.unparsed("index", String.valueOf(i))),
                    Component.text(String.format("%s: %.0f, %.0f, %.0f",
                            location.world(), location.x(), location.y(), location.z())),
                    services.t("gui.barrel.item-delete")));
        }
        inventory.setItem(BACK_SLOT, MenuItems.back(services.messages()));
        inventory.setItem(ADD_SLOT, MenuItems.of(Material.LIME_CONCRETE,
                services.t("gui.barrel.add"),
                services.t("gui.barrel.add-lore"),
                services.t("gui.barrel.add-cmd-hint")));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new MainMenu(services));
            return;
        }
        if (slot == ADD_SLOT) {
            Block block = player.getLocation().getBlock();
            services.config().getBarrels().add(new LocationConfig(block.getWorld().getName(),
                    block.getX(), block.getY(), block.getZ(), 0f, 0f));
            services.config().saveBarrels();
            player.sendMessage(services.t("gui.barrel.added",
                    Placeholder.unparsed("x", String.valueOf(block.getX())),
                    Placeholder.unparsed("y", String.valueOf(block.getY())),
                    Placeholder.unparsed("z", String.valueOf(block.getZ()))));
            manager.refresh(player);
            return;
        }
        List<LocationConfig> barrels = services.config().getBarrels();
        if (slot < 0 || slot >= barrels.size()) {
            return;
        }
        int index = slot;
        manager.open(player, new ConfirmMenu(services.messages(),
                services.t("gui.barrel.confirm-delete", Placeholder.unparsed("index", String.valueOf(index))),
                () -> {
                    if (index < services.config().getBarrels().size()) {
                        services.config().getBarrels().remove(index);
                        services.config().saveBarrels();
                        player.sendMessage(services.t("gui.barrel.deleted"));
                    }
                },
                () -> new BarrelMenu(services)));
    }
}
