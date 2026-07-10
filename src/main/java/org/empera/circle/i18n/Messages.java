package org.empera.circle.i18n;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Localization service. Bundled language files are copied to plugins/LastCircle/lang/ on first
 * run; the active language comes from config.yml ("language"). Message strings use MiniMessage
 * markup (e.g. {@code <green>...}) so translators control colors/formatting too. Any key
 * missing from the active language falls back to English, then to the key itself.
 */
public class Messages {

    public static final List<String> SUPPORTED_LANGUAGES =
            List.of("en", "tr", "zh", "es", "hi", "pt", "ru", "ja", "ko", "bn", "fr");
    private static final String FALLBACK_LANGUAGE = "en";

    private final JavaPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private YamlConfiguration active;
    private YamlConfiguration fallback;
    /**
     * Parsed components for placeholder-less keys - GUI menus request the same static labels
     * on every open, so each key is MiniMessage-parsed once per language load instead of
     * every call.
     */
    private final Map<String, Component> componentCache = new HashMap<>();

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        componentCache.clear();
        File dir = new File(plugin.getDataFolder(), "lang");
        dir.mkdirs();
        for (String code : SUPPORTED_LANGUAGES) {
            if (!new File(dir, code + ".yml").exists()) {
                try {
                    plugin.saveResource("lang/" + code + ".yml", false);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Bundled language file missing: " + code + ".yml");
                }
            }
        }
        fallback = YamlConfiguration.loadConfiguration(new File(dir, FALLBACK_LANGUAGE + ".yml"));
        String code = plugin.getConfig().getString("language", FALLBACK_LANGUAGE).toLowerCase(Locale.ROOT);
        File activeFile = new File(dir, code + ".yml");
        if (activeFile.exists()) {
            active = YamlConfiguration.loadConfiguration(activeFile);
        } else {
            plugin.getLogger().warning("Language '" + code + "' not found in lang/, using English.");
            active = fallback;
        }
        plugin.getLogger().info("Language: " + code);
    }

    public String raw(String key) {
        String value = active.getString(key);
        if (value == null) {
            value = fallback.getString(key);
        }
        return value != null ? value : key;
    }

    public Component msg(String key, TagResolver... resolvers) {
        if (resolvers.length == 0) {
            return componentCache.computeIfAbsent(key, k -> miniMessage.deserialize(raw(k)));
        }
        return miniMessage.deserialize(raw(key), resolvers);
    }
}
