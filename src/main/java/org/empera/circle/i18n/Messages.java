package org.empera.circle.i18n;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Localization service. Bundled language files are copied to plugins/LastCircle/lang/ on first
 * run; the active language comes from config.yml ("language"). Message strings use MiniMessage
 * markup (e.g. {@code <green>...}) so translators control colors/formatting too.
 *
 * <p>Key resolution order: the admin's on-disk file (their edits win), then the same language
 * bundled in the jar, then bundled English, then the key itself. Reading the bundled copies
 * straight from the jar means keys added in a plugin update resolve correctly even when the
 * admin's on-disk files predate them - otherwise a missing key would render as its raw name.
 */
public class Messages {

    public static final List<String> SUPPORTED_LANGUAGES =
            List.of("en", "tr", "zh", "es", "hi", "pt", "ru", "ja", "ko", "bn", "fr");
    private static final String FALLBACK_LANGUAGE = "en";

    private final JavaPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private YamlConfiguration active;
    private YamlConfiguration activeBundled;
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
        fallback = loadBundled(FALLBACK_LANGUAGE);
        String code = plugin.getConfig().getString("language", FALLBACK_LANGUAGE).toLowerCase(Locale.ROOT);
        File activeFile = new File(dir, code + ".yml");
        if (activeFile.exists()) {
            active = YamlConfiguration.loadConfiguration(activeFile);
        } else {
            plugin.getLogger().warning("Language '" + code + "' not found in lang/, using English.");
            active = fallback;
        }
        activeBundled = loadBundled(code);
        plugin.getLogger().info("Language: " + code);
    }

    /** Loads a language file straight from the jar (always the current, complete version). */
    private YamlConfiguration loadBundled(String code) {
        InputStream in = plugin.getResource("lang/" + code + ".yml");
        if (in == null) {
            return new YamlConfiguration();
        }
        try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        } catch (Exception e) {
            return new YamlConfiguration();
        }
    }

    public String raw(String key) {
        String value = active.getString(key);
        if (value == null && activeBundled != null) {
            value = activeBundled.getString(key);
        }
        if (value == null && fallback != null) {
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
