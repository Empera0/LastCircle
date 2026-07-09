package org.empera.circle.gui;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.empera.circle.i18n.Messages;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Captures the next chat message of a player as free-text input for the GUI (names, numbers),
 * since chest menus can't take keyboard input. Cancellable with the localized cancel word (or
 * "cancel"), times out after 30s.
 */
public class ChatPrompt implements Listener {

    private static final int TIMEOUT_SECONDS = 30;

    private record Pending(Consumer<String> callback, BukkitTask timeoutTask) {
    }

    private final JavaPlugin plugin;
    private final Messages messages;
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    public ChatPrompt(JavaPlugin plugin, Messages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    public void ask(Player player, String instructionKey, Consumer<String> onInput) {
        cancel(player.getUniqueId());
        player.closeInventory();
        player.sendMessage(messages.msg(instructionKey)
                .append(messages.msg("prompt.hint",
                        Placeholder.unparsed("word", messages.raw("prompt.cancel-word")),
                        Placeholder.unparsed("seconds", String.valueOf(TIMEOUT_SECONDS)))));
        BukkitTask timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (pending.remove(player.getUniqueId()) != null) {
                player.sendMessage(messages.msg("prompt.timeout"));
            }
        }, 20L * TIMEOUT_SECONDS);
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
            if (text.equalsIgnoreCase(messages.raw("prompt.cancel-word")) || text.equalsIgnoreCase("cancel")) {
                event.getPlayer().sendMessage(messages.msg("prompt.cancelled"));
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
