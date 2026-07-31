package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.empera.circle.config.ArenaConfig;
import org.empera.circle.config.LocationConfig;

import java.io.IOException;

public class ArenaEditMenu implements Menu {

    private final GuiServices services;
    private final String arenaName;

    public ArenaEditMenu(GuiServices services, String arenaName) {
        this.services = services;
        this.arenaName = arenaName;
    }

    private ArenaConfig arena() {
        return services.config().getArenas().get(arenaName);
    }

    @Override
    public Component title() {
        return services.t("gui.arena.edit-title", Placeholder.unparsed("name", arenaName));
    }

    @Override
    public int size() {
        return 27;
    }

    @Override
    public void populate(Inventory inventory, Player viewer) {
        ArenaConfig arena = arena();
        if (arena == null) {
            return;
        }
        inventory.setItem(0, MenuItems.back(services.messages()));
        inventory.setItem(10, MenuItems.of(Material.COMPASS,
                services.t("gui.arena.set-origin"),
                arena.getOrigin() == null
                        ? services.t("gui.arena.origin-state-unset")
                        : services.t("gui.arena.origin-state-set",
                        Placeholder.unparsed("coords", describe(arena.getOrigin())))));
        inventory.setItem(12, MenuItems.of(Material.PAPER,
                services.t("gui.arena.pick-schematic"),
                services.t("gui.arena.pick-schematic-current", Placeholder.unparsed("current",
                        arena.getSchematicFile() == null ? services.messages().raw("gui.none") : arena.getSchematicFile()))));
        inventory.setItem(14, MenuItems.of(Material.PISTON,
                services.t("gui.arena.paste"), services.t("gui.arena.paste-lore")));
        ArenaConfig.BorderConfig border = arena.getBorder();
        inventory.setItem(16, MenuItems.of(Material.SHIELD,
                services.t("gui.arena.border"),
                border == null
                        ? services.t("gui.arena.border-state-unset")
                        : services.t("gui.arena.border-state-set",
                        Placeholder.unparsed("initial", String.format("%.0f", border.initialSize())),
                        Placeholder.unparsed("final", String.format("%.0f", border.finalSize()))),
                services.t("gui.arena.border-center-lore")));
        boolean isActive = arenaName.equals(services.config().getActiveArenaName());
        inventory.setItem(18, MenuItems.of(isActive ? Material.NETHER_STAR : Material.EMERALD,
                services.t("gui.arena.set-active"),
                isActive ? services.t("gui.arena.is-active") : services.t("gui.click-select")));
        inventory.setItem(22, MenuItems.of(Material.BARRIER, services.t("gui.arena.delete")));
    }

    private String describe(LocationConfig location) {
        return String.format("%.0f, %.0f, %.0f", location.x(), location.y(), location.z());
    }

    @Override
    public void onClick(MenuManager manager, Player player, int slot, ClickType click) {
        ArenaConfig arena = arena();
        if (arena == null) {
            manager.open(player, new ArenaListMenu(services));
            return;
        }
        switch (slot) {
            case 0 -> manager.open(player, new ArenaListMenu(services));
            case 10 -> {
                arena.setOrigin(LocationConfig.fromBukkit(player.getLocation()));
                services.config().saveArenas();
                player.sendMessage(services.t("arena.origin-set", Placeholder.unparsed("name", arenaName)));
                manager.refresh(player);
            }
            case 12 -> manager.open(player, new SchematicPickerMenu(services, arenaName));
            case 18 -> {
                services.config().setActiveArenaName(arenaName);
                player.sendMessage(services.t("arena.set-active", Placeholder.unparsed("name", arenaName)));
                manager.refresh(player);
            }
            case 14 -> {
                try {
                    services.arenas().pasteArena(arena);
                    player.sendMessage(services.t("arena.pasted", Placeholder.unparsed("name", arenaName)));
                } catch (IOException | IllegalStateException e) {
                    player.sendMessage(services.t("arena.paste-failed",
                            Placeholder.unparsed("error", String.valueOf(e.getMessage()))));
                }
            }
            case 16 -> services.prompt().ask(player, "gui.arena.prompt-border", input -> {
                String[] parts = input.trim().split("\\s+");
                if (parts.length < 4) {
                    player.sendMessage(services.t("gui.arena.border-invalid"));
                    manager.open(player, this);
                    return;
                }
                try {
                    arena.setBorder(new ArenaConfig.BorderConfig(
                            player.getLocation().getX(), player.getLocation().getZ(),
                            Double.parseDouble(parts[0]), Double.parseDouble(parts[1]),
                            Integer.parseInt(parts[2]), Integer.parseInt(parts[3])));
                    services.config().saveArenas();
                    player.sendMessage(services.t("arena.border-set",
                            Placeholder.unparsed("name", arenaName),
                            Placeholder.unparsed("initial", parts[0]), Placeholder.unparsed("final", parts[1]),
                            Placeholder.unparsed("delay", parts[2]), Placeholder.unparsed("duration", parts[3])));
                } catch (NumberFormatException e) {
                    player.sendMessage(services.t("gui.arena.border-invalid"));
                }
                manager.open(player, this);
            });
            case 22 -> manager.open(player, new ConfirmMenu(services.messages(),
                    services.t("gui.arena.confirm-delete", Placeholder.unparsed("name", arenaName)),
                    () -> {
                        services.config().getArenas().remove(arenaName);
                        services.config().saveArenas();
                        player.sendMessage(services.t("arena.deleted", Placeholder.unparsed("name", arenaName)));
                    },
                    () -> new ArenaListMenu(services)));
            default -> {
            }
        }
    }
}
