package org.empera.circle.arena;

import com.sk89q.worldedit.extent.clipboard.Clipboard;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.config.ArenaConfig;
import org.empera.circle.config.LocationConfig;

import java.io.File;
import java.io.IOException;

public class ArenaManager {

    private final JavaPlugin plugin;
    private final SchematicService schematicService = new SchematicService();

    public ArenaManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public File resolveSchematicFile(ArenaConfig arena) {
        return new File(plugin.getDataFolder(), "schematics/" + arena.getSchematicFile());
    }

    /**
     * Pastes the arena's schematic at its configured origin. Also used to reset an arena
     * between matches: pasting again overwrites any blocks players broke/placed, since the
     * schematic's air blocks are included in the paste (see SchematicService#paste).
     */
    public void pasteArena(ArenaConfig arena) throws IOException {
        if (!arena.isReady()) {
            throw new IllegalStateException("Arena '" + arena.getName() + "' is missing a schematic or origin");
        }
        LocationConfig origin = arena.getOrigin();
        World world = Bukkit.getWorld(origin.world());
        if (world == null) {
            throw new IllegalStateException("World '" + origin.world() + "' is not loaded");
        }
        File schematicFile = resolveSchematicFile(arena);
        if (!schematicFile.exists()) {
            throw new IOException("Schematic file not found: " + schematicFile.getPath());
        }
        Clipboard clipboard = schematicService.load(schematicFile);
        schematicService.paste(clipboard, world, (int) origin.x(), (int) origin.y(), (int) origin.z());
    }
}
