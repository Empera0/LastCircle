package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;

public class KitMenu implements Menu {

    private static final int BACK_SLOT = 45;
    private static final int NEW_SLOT = 49;

    private final GuiServices services;

    public KitMenu(GuiServices services) {
        this.services = services;
    }

    @Override
    public Component title() {
        return Component.text("Kitler", NamedTextColor.LIGHT_PURPLE);
    }

    @Override
    public int size() {
        return 54;
    }

    private List<String> kitNames() {
        return new ArrayList<>(services.kit().getKitNames());
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        List<String> names = kitNames();
        String active = services.kit().getActiveKit();
        for (int i = 0; i < names.size() && i < BACK_SLOT; i++) {
            String name = names.get(i);
            boolean isActive = name.equals(active);
            inventory.setItem(i, MenuItems.of(isActive ? Material.ENDER_CHEST : Material.CHEST,
                    Component.text(name, isActive ? NamedTextColor.GREEN : NamedTextColor.WHITE),
                    Component.text(isActive ? "✔ aktif kit" : "Sol tık: aktif kit yap", NamedTextColor.GRAY),
                    Component.text("Shift+sol tık: üzerinde dene", NamedTextColor.GRAY),
                    Component.text("Sağ tık: sil", NamedTextColor.RED)));
        }
        inventory.setItem(BACK_SLOT, MenuItems.back());
        inventory.setItem(NEW_SLOT, MenuItems.of(Material.LIME_CONCRETE,
                Component.text("Yeni kit kaydet", NamedTextColor.GREEN),
                Component.text("Şu anki envanterin (zırh dahil) kaydedilir", NamedTextColor.GRAY),
                Component.text("İsim sohbetten girilir", NamedTextColor.GRAY)));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new MainMenu(services));
            return;
        }
        if (slot == NEW_SLOT) {
            services.prompt().ask(player, "Yeni kitin adını yaz:", input -> {
                String name = input.split("\\s+")[0];
                services.kit().saveKit(name, player);
                player.sendMessage(Component.text("Envanterin '" + name + "' kiti olarak kaydedildi.", NamedTextColor.GREEN));
                manager.open(player, this);
            });
            return;
        }
        List<String> names = kitNames();
        if (slot < 0 || slot >= names.size()) {
            return;
        }
        String name = names.get(slot);
        if (click == ClickType.RIGHT) {
            manager.open(player, new ConfirmMenu(
                    Component.text("'" + name + "' kiti silinsin mi?", NamedTextColor.RED),
                    () -> {
                        services.kit().deleteKit(name);
                        player.sendMessage(Component.text("Kit silindi: " + name, NamedTextColor.YELLOW));
                    },
                    () -> new KitMenu(services)));
            return;
        }
        if (click == ClickType.SHIFT_LEFT) {
            player.getInventory().clear();
            services.kit().applyKit(name, player);
            player.sendMessage(Component.text("'" + name + "' kiti üzerine giydirildi (deneme).", NamedTextColor.GREEN));
            return;
        }
        services.kit().setActiveKit(name);
        player.sendMessage(Component.text("Aktif kit: " + name, NamedTextColor.GREEN));
        manager.refresh(player);
    }
}
