package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;

import java.util.function.Supplier;

public class ConfirmMenu implements Menu {

    private final Component question;
    private final Runnable onConfirm;
    private final Supplier<Menu> returnMenu;

    public ConfirmMenu(Component question, Runnable onConfirm, Supplier<Menu> returnMenu) {
        this.question = question;
        this.onConfirm = onConfirm;
        this.returnMenu = returnMenu;
    }

    @Override
    public Component title() {
        return Component.text("Emin misin?", NamedTextColor.DARK_RED);
    }

    @Override
    public int size() {
        return 27;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        inventory.setItem(4, MenuItems.of(Material.PAPER, question));
        inventory.setItem(11, MenuItems.of(Material.LIME_CONCRETE, Component.text("Onayla", NamedTextColor.GREEN)));
        inventory.setItem(15, MenuItems.of(Material.RED_CONCRETE, Component.text("Vazgeç", NamedTextColor.RED)));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == 11) {
            onConfirm.run();
            manager.open(player, returnMenu.get());
        } else if (slot == 15) {
            manager.open(player, returnMenu.get());
        }
    }
}
