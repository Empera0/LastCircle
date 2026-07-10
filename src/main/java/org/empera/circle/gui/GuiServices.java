package org.empera.circle.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.arena.ArenaManager;
import org.empera.circle.config.ConfigManager;
import org.empera.circle.config.ReloadService;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.LobbyService;
import org.empera.circle.i18n.Messages;
import org.empera.circle.kit.KitService;
import org.empera.circle.team.TeamColorRegistry;
import org.empera.circle.team.TeamManager;

/** Bundles the managers every menu needs so menu constructors stay short. */
public record GuiServices(JavaPlugin plugin, ConfigManager config, TeamManager teams,
                          TeamColorRegistry colorRegistry, ArenaManager arenas, GameManager game,
                          ChatPrompt prompt, LobbyService lobby, KitService kit, Messages messages,
                          ReloadService reload) {

    /** Shorthand for a localized message. */
    public Component t(String key, TagResolver... resolvers) {
        return messages.msg(key, resolvers);
    }
}
