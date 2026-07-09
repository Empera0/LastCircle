package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
        return services.t("gui.kit.title");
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
                    services.t(isActive ? "gui.kit.active" : "gui.kit.select-hint"),
                    services.t("gui.kit.try-hint"),
                    services.t("gui.kit.delete-hint")));
        }
        inventory.setItem(BACK_SLOT, MenuItems.back(services.messages()));
        inventory.setItem(NEW_SLOT, MenuItems.of(Material.LIME_CONCRETE,
                services.t("gui.kit.new"),
                services.t("gui.kit.new-lore"),
                services.t("gui.kit.new-lore2")));
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        if (slot == BACK_SLOT) {
            manager.open(player, new MainMenu(services));
            return;
        }
        if (slot == NEW_SLOT) {
            services.prompt().ask(player, "gui.kit.prompt-name", input -> {
                String name = input.split("\\s+")[0];
                services.kit().saveKit(name, player);
                player.sendMessage(services.t("kit.saved", Placeholder.unparsed("name", name)));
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
            manager.open(player, new ConfirmMenu(services.messages(),
                    services.t("gui.kit.confirm-delete", Placeholder.unparsed("name", name)),
                    () -> {
                        services.kit().deleteKit(name);
                        player.sendMessage(services.t("kit.deleted", Placeholder.unparsed("name", name)));
                    },
                    () -> new KitMenu(services)));
            return;
        }
        if (click == ClickType.SHIFT_LEFT) {
            player.getInventory().clear();
            services.kit().applyKit(name, player);
            player.sendMessage(services.t("kit.tried", Placeholder.unparsed("name", name)));
            return;
        }
        services.kit().setActiveKit(name);
        player.sendMessage(services.t("kit.selected", Placeholder.unparsed("name", name)));
        manager.refresh(player);
    }
}
