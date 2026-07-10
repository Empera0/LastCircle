package org.empera.circle.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.empera.circle.gui.GuiServices;
import org.empera.circle.gui.LobbyItems;
import org.empera.circle.gui.MainMenu;
import org.empera.circle.gui.MenuManager;
import org.empera.circle.gui.TeamSelectMenu;

public class LobbyItemListener implements Listener {

    private final LobbyItems lobbyItems;
    private final MenuManager menuManager;
    private final GuiServices services;

    public LobbyItemListener(LobbyItems lobbyItems, MenuManager menuManager, GuiServices services) {
        this.lobbyItems = lobbyItems;
        this.menuManager = menuManager;
        this.services = services;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() == Action.PHYSICAL) {
            return;
        }
        Player player = event.getPlayer();
        if (lobbyItems.isTeamSelector(event.getItem())) {
            event.setCancelled(true);
            if (player.hasPermission("lastcircle.command.join")) {
                menuManager.open(player, new TeamSelectMenu(services));
            }
        } else if (lobbyItems.isAdminMenu(event.getItem())) {
            event.setCancelled(true);
            if (player.hasPermission("lastcircle.menu")) {
                menuManager.open(player, new MainMenu(services));
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (lobbyItems.isLobbyItem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    /** Keeps lobby items pinned to their hotbar slots (no stashing them in containers). */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (lobbyItems.isLobbyItem(event.getCurrentItem())
                || lobbyItems.isLobbyItem(event.getCursor())) {
            event.setCancelled(true);
        }
    }
}
