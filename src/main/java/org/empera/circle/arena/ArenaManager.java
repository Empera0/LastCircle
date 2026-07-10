package org.empera.circle.arena;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.function.mask.BlockTypeMask;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.block.BlockType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;
import org.empera.circle.config.ArenaConfig;
import org.empera.circle.config.LocationConfig;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class ArenaManager {

    /**
     * Cache entry invalidated when the schematic file on disk changes. The clipboard is held
     * softly: on memory-constrained hosts (the target is 1GB heaps) the GC reclaims it under
     * pressure and the next paste simply re-reads the file instead of risking an OOM.
     */
    private record CachedClipboard(long lastModified, long fileSize,
                                   java.lang.ref.SoftReference<Clipboard> clipboard) {
    }

    private final JavaPlugin plugin;
    private final SchematicService schematicService = new SchematicService();
    /** World-space bounding box of each arena's last paste, used to scope block replacements. */
    private final Map<String, CuboidRegion> pastedRegions = new HashMap<>();
    /**
     * Parsed schematics kept in memory so the twice-per-match paste (start + reset) doesn't
     * re-read and re-parse the file from disk on the main thread every time.
     */
    private final Map<String, CachedClipboard> clipboardCache = new HashMap<>();

    public ArenaManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void clearClipboardCache() {
        clipboardCache.clear();
    }

    private Clipboard loadClipboard(File schematicFile) throws IOException {
        String key = schematicFile.getAbsolutePath();
        CachedClipboard cached = clipboardCache.get(key);
        if (cached != null && cached.lastModified() == schematicFile.lastModified()
                && cached.fileSize() == schematicFile.length()) {
            Clipboard clipboard = cached.clipboard().get();
            if (clipboard != null) {
                return clipboard;
            }
        }
        Clipboard clipboard = schematicService.load(schematicFile);
        clipboardCache.put(key, new CachedClipboard(schematicFile.lastModified(), schematicFile.length(),
                new java.lang.ref.SoftReference<>(clipboard)));
        return clipboard;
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
        Clipboard clipboard = loadClipboard(schematicFile);
        BlockVector3 target = BlockVector3.at((int) origin.x(), (int) origin.y(), (int) origin.z());
        BlockVector3 offset = target.subtract(clipboard.getOrigin());
        pastedRegions.put(arena.getName(), new CuboidRegion(BukkitAdapter.adapt(world),
                clipboard.getMinimumPoint().add(offset), clipboard.getMaximumPoint().add(offset)));
        schematicService.paste(clipboard, world, target.x(), target.y(), target.z());
    }

    /**
     * Replaces every occurrence of the given materials inside the arena's pasted bounding box
     * with bedrock — used when a team is eliminated so its slice "collapses" into neutral,
     * walkable ground.
     */
    public void collapseTeamBlocks(ArenaConfig arena, Set<Material> materials) {
        CuboidRegion region = pastedRegions.get(arena.getName());
        if (region == null || materials.isEmpty()) {
            return;
        }
        LocationConfig origin = arena.getOrigin();
        World world = Bukkit.getWorld(origin.world());
        if (world == null) {
            return;
        }
        Set<BlockType> blockTypes = materials.stream()
                .map(BukkitAdapter::asBlockType)
                .collect(Collectors.toSet());
        try (EditSession editSession = WorldEdit.getInstance().newEditSessionBuilder()
                .world(BukkitAdapter.adapt(world))
                .build()) {
            BlockTypeMask mask = new BlockTypeMask(editSession, blockTypes);
            editSession.replaceBlocks(region, mask,
                    BukkitAdapter.asBlockType(Material.BEDROCK).getDefaultState());
        } catch (WorldEditException e) {
            throw new RuntimeException("Failed to collapse team blocks in arena '" + arena.getName() + "'", e);
        }
    }
}
