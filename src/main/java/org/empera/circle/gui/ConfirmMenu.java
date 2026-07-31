package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.i18n.Messages;

import java.util.function.Supplier;

public class ConfirmMenu implements Menu {

    private final Messages messages;
    private final Component question;
    private final Runnable onConfirm;
    private final Supplier<Menu> returnMenu;

    public ConfirmMenu(Messages messages, Component question, Runnable onConfirm, Supplier<Menu> returnMenu) {
        this.messages = messages;
        this.question = question;
        this.onConfirm = onConfirm;
        this.returnMenu = returnMenu;
    }

    @Override
    public Component title() {
        return messages.msg("gui.confirm.title");
    }

    @Override
    public int size() {
        return 27;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        inventory.setItem(4, MenuItems.of(Material.PAPER, question));
        inventory.setItem(11, MenuItems.of(Material.LIME_CONCRETE, messages.msg("gui.confirm.accept")));
        inventory.setItem(15, MenuItems.of(Material.RED_CONCRETE, messages.msg("gui.confirm.deny")));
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
