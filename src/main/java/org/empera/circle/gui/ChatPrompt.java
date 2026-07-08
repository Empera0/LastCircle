package org.empera.circle.gui;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Captures the next chat message of a player as free-text input for the GUI (names, numbers),
 * since chest menus can't take keyboard input. Cancellable with "iptal", times out after 30s.
 */
public class ChatPrompt implements Listener {

    private static final long TIMEOUT_TICKS = 20L * 30L;

    private record Pending(Consumer<String> callback, BukkitTask timeoutTask) {
    }

    private final JavaPlugin plugin;
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    public ChatPrompt(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void ask(Player player, String instruction, Consumer<String> onInput) {
        cancel(player.getUniqueId());
        player.closeInventory();
        player.sendMessage(Component.text(instruction, NamedTextColor.AQUA)
                .append(Component.text(" (iptal için 'iptal' yaz — 30 saniye)", NamedTextColor.GRAY)));
        BukkitTask timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (pending.remove(player.getUniqueId()) != null) {
                player.sendMessage(Component.text("Süre doldu, işlem iptal edildi.", NamedTextColor.RED));
            }
        }, TIMEOUT_TICKS);
        pending.put(player.getUniqueId(), new Pending(onInput, timeout));
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Pending prompt = pending.remove(event.getPlayer().getUniqueId());
        if (prompt == null) {
            return;
        }
        event.setCancelled(true);
        prompt.timeoutTask().cancel();
        String text = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (text.equalsIgnoreCase("iptal") || text.equalsIgnoreCase("cancel")) {
                event.getPlayer().sendMessage(Component.text("İptal edildi.", NamedTextColor.RED));
                return;
            }
            prompt.callback().accept(text);
        });
    }

    private void cancel(UUID playerId) {
        Pending prompt = pending.remove(playerId);
        if (prompt != null) {
            prompt.timeoutTask().cancel();
        }
    }
}
