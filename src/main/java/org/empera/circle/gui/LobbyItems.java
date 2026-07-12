package org.empera.circle.gui;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.empera.circle.i18n.Messages;

/**
 * Hotbar items handed out in the lobby: everyone with join permission gets the team-selector
 * compass; menu-permission holders additionally get the settings nether star. Items are tagged
 * via PersistentData so the interact listener recognizes them reliably (names are localized
 * and can't be used as identity).
 */
public class LobbyItems {

    private static final NamespacedKey ITEM_KEY = new NamespacedKey("lastcircle", "hotbar-item");
    private static final String TEAM_SELECTOR = "team_selector";
    private static final String ADMIN_MENU = "admin_menu";
    private static final int TEAM_SELECTOR_SLOT = 0;
    private static final int ADMIN_MENU_SLOT = 8;

    private final Messages messages;

    public LobbyItems(Messages messages) {
        this.messages = messages;
    }

    /** Idempotent: strips previously given lobby items, then hands out what the player may hold. */
    public void give(Player player) {
        removeAll(player);
        if (player.hasPermission("lastcircle.command.join")) {
            // A banner (not a compass): compasses trigger a client-side teleport/locator action
            // on right-click for some client + ViaVersion combinations.
            player.getInventory().setItem(TEAM_SELECTOR_SLOT, tagged(
                    MenuItems.of(Material.WHITE_BANNER,
                            messages.msg("items.team-selector"),
                            messages.msg("items.team-selector-lore")),
                    TEAM_SELECTOR));
        }
        if (player.hasPermission("lastcircle.menu")) {
            player.getInventory().setItem(ADMIN_MENU_SLOT, tagged(
                    MenuItems.of(Material.NETHER_STAR,
                            messages.msg("items.admin-menu"),
                            messages.msg("items.admin-menu-lore")),
                    ADMIN_MENU));
        }
    }

    public void removeAll(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (tagOf(contents[slot]) != null) {
                player.getInventory().setItem(slot, null);
            }
        }
    }

    public boolean isTeamSelector(ItemStack item) {
        return TEAM_SELECTOR.equals(tagOf(item));
    }

    public boolean isAdminMenu(ItemStack item) {
        return ADMIN_MENU.equals(tagOf(item));
    }

    public boolean isLobbyItem(ItemStack item) {
        return tagOf(item) != null;
    }

    private ItemStack tagged(ItemStack item, String tag) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(ITEM_KEY, PersistentDataType.STRING, tag);
        item.setItemMeta(meta);
        return item;
    }

    private String tagOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        PersistentDataContainer container = item.getItemMeta().getPersistentDataContainer();
        return container.get(ITEM_KEY, PersistentDataType.STRING);
    }
}
