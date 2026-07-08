package org.empera.circle.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MenuManager implements Listener {

    private record OpenMenu(Menu menu, Inventory inventory) {
    }

    private final Map<UUID, OpenMenu> open = new HashMap<>();

    public void open(Player player, Menu menu) {
        Inventory inventory = Bukkit.createInventory(null, menu.size(), menu.title());
        menu.populate(inventory, player);
        // openInventory fires the close event for the previous view first, which clears the
        // stale map entry - so the new entry must be stored after this call, not before.
        player.openInventory(inventory);
        open.put(player.getUniqueId(), new OpenMenu(menu, inventory));
    }

    public void refresh(Player player) {
        OpenMenu current = open.get(player.getUniqueId());
        if (current != null) {
            current.inventory().clear();
            current.menu().populate(current.inventory(), player);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        OpenMenu current = open.get(event.getWhoClicked().getUniqueId());
        if (current == null) {
            return;
        }
        event.setCancelled(true);
        if (!current.inventory().equals(event.getClickedInventory())) {
            return;
        }
        if (event.getCurrentItem() == null || event.getCurrentItem().getType().isAir()) {
            return;
        }
        if (event.getWhoClicked() instanceof Player player) {
            current.menu().onClick(this, player, event.getSlot(), event.getClick());
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (open.containsKey(event.getWhoClicked().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        OpenMenu current = open.get(event.getPlayer().getUniqueId());
        if (current != null && current.inventory().equals(event.getInventory())) {
            open.remove(event.getPlayer().getUniqueId());
        }
    }
}
