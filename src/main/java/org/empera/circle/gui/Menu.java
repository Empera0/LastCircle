package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;

public interface Menu {

    Component title();

    int size();

    void populate(Inventory inventory, Player viewer);

    void onClick(MenuManager manager, Player player, int slot, ClickType click);
}
