package org.empera.circle.game;

import org.bukkit.block.Block;

import java.util.HashSet;
import java.util.Set;

/**
 * Remembers which blocks players placed during the current match so break rules can tell
 * player-placed blocks apart from the pasted template. Positions are packed into a single
 * long (26/12/26 bits for x/y/z, the vanilla chunk-key layout) instead of holding Location
 * objects - the set lives on a 1GB-heap target and is cleared on every match boundary since
 * the schematic re-paste restores the template anyway.
 */
public class PlacedBlockTracker {

    private final Set<Long> placed = new HashSet<>();

    private static long pack(Block block) {
        return ((long) block.getX() & 0x3FFFFFFL) << 38
                | ((long) block.getZ() & 0x3FFFFFFL) << 12
                | ((long) block.getY() & 0xFFFL);
    }

    public void add(Block block) {
        placed.add(pack(block));
    }

    public boolean contains(Block block) {
        return placed.contains(pack(block));
    }

    public void remove(Block block) {
        placed.remove(pack(block));
    }

    public void clear() {
        placed.clear();
    }
}
