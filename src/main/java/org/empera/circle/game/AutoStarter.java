package org.empera.circle.game;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.i18n.Messages;
import org.empera.circle.team.TeamManager;

/**
 * Optional automatic match start: while the game is WAITING and enough teams have online
 * members, runs a chat countdown and starts the match. Cancels itself if players leave and
 * the requirement breaks. Admins can still start matches manually at any time.
 */
public class AutoStarter {

    private static final long CHECK_PERIOD_TICKS = 20L * 5L;

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final TeamManager teamManager;
    private final GameManager gameManager;
    private final Messages messages;

    private BukkitTask checkTask;
    private BukkitTask countdownTask;

    public AutoStarter(JavaPlugin plugin, ConfigManager configManager, TeamManager teamManager,
                       GameManager gameManager, Messages messages) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.teamManager = teamManager;
        this.gameManager = gameManager;
        this.messages = messages;
    }

    public void enable() {
        checkTask = Bukkit.getScheduler().runTaskTimer(plugin, this::check, CHECK_PERIOD_TICKS, CHECK_PERIOD_TICKS);
    }

    public void disable() {
        if (checkTask != null) {
            checkTask.cancel();
            checkTask = null;
        }
        cancelCountdown();
    }

    private boolean isEnabled() {
        return plugin.getConfig().getBoolean("auto-start.enabled", false);
    }

    private int minTeams() {
        return Math.max(2, plugin.getConfig().getInt("auto-start.min-teams", 2));
    }

    private String arenaName() {
        String configured = plugin.getConfig().getString("auto-start.arena", "");
        if (configured != null && !configured.isBlank()) {
            return configured;
        }
        return configManager.getArenas().size() == 1
                ? configManager.getArenas().keySet().iterator().next()
                : null;
    }

    private int eligibleTeams() {
        int count = 0;
        for (var team : teamManager.getTeams().values()) {
            if (team.hasOnlineMember()) {
                count++;
            }
        }
        return count;
    }

    private void check() {
        if (!isEnabled() || countdownTask != null || gameManager.getState() != GameState.WAITING) {
            return;
        }
        if (eligibleTeams() < minTeams() || arenaName() == null) {
            return;
        }
        beginCountdown();
    }

    private void beginCountdown() {
        int delaySeconds = Math.max(5, plugin.getConfig().getInt("auto-start.delay-seconds", 30));
        Bukkit.broadcast(messages.msg("autostart.announce",
                Placeholder.unparsed("seconds", String.valueOf(delaySeconds))));
        countdownTask = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            private int remaining = delaySeconds;

            @Override
            public void run() {
                if (gameManager.getState() != GameState.WAITING || eligibleTeams() < minTeams()) {
                    Bukkit.broadcast(messages.msg("autostart.cancelled"));
                    cancelCountdown();
                    return;
                }
                remaining -= 1;
                if (remaining <= 0) {
                    cancelCountdown();
                    String arena = arenaName();
                    if (arena == null || !gameManager.start(arena)) {
                        Bukkit.broadcast(messages.msg("autostart.failed"));
                    }
                    return;
                }
                if (remaining <= 5 || remaining == 10 || remaining % 30 == 0) {
                    Bukkit.broadcast(messages.msg("autostart.countdown",
                            Placeholder.unparsed("seconds", String.valueOf(remaining))));
                    for (Player online : Bukkit.getOnlinePlayers()) {
                        online.playSound(online.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.4f);
                    }
                }
            }
        }, 20L, 20L);
    }

    private void cancelCountdown() {
        if (countdownTask != null) {
            countdownTask.cancel();
            countdownTask = null;
        }
    }
}
