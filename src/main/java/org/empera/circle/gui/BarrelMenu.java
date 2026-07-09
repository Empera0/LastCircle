package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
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
        return Component.text("Loot Varilleri", NamedTextColor.YELLOW);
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
                    Component.text("Varil #" + i, NamedTextColor.YELLOW),
                    Component.text(String.format("%s: %.0f, %.0f, %.0f",
                            location.world(), location.x(), location.y(), location.z()), NamedTextColor.GRAY),
                    Component.text("Silmek için tıkla", NamedTextColor.RED)));
        }
        inventory.setItem(BACK_SLOT, MenuItems.back());
        inventory.setItem(ADD_SLOT, MenuItems.of(Material.LIME_CONCRETE,
                Component.text("Buraya varil ekle", NamedTextColor.GREEN),
                Component.text("Bulunduğun bloğa kaydedilir", NamedTextColor.GRAY),
                Component.text("Baktığın bloğa eklemek için: /circle barrel add", NamedTextColor.DARK_GRAY)));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new MainMenu(services));
            return;
        }
        if (slot == ADD_SLOT) {
            org.bukkit.block.Block block = player.getLocation().getBlock();
            services.config().getBarrels().add(new LocationConfig(block.getWorld().getName(),
                    block.getX(), block.getY(), block.getZ(), 0f, 0f));
            services.config().saveBarrels();
            player.sendMessage(Component.text("Varil konumu eklendi: "
                    + block.getX() + ", " + block.getY() + ", " + block.getZ(), NamedTextColor.GREEN));
            manager.refresh(player);
            return;
        }
        List<LocationConfig> barrels = services.config().getBarrels();
        if (slot < 0 || slot >= barrels.size()) {
            return;
        }
        int index = slot;
        manager.open(player, new ConfirmMenu(
                Component.text("Varil #" + index + " silinsin mi?", NamedTextColor.RED),
                () -> {
                    if (index < services.config().getBarrels().size()) {
                        services.config().getBarrels().remove(index);
                        services.config().saveBarrels();
                        player.sendMessage(Component.text("Varil silindi.", NamedTextColor.YELLOW));
                    }
                },
                () -> new BarrelMenu(services)));
    }
}
