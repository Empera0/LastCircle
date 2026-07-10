package org.empera.circle.team;

import net.kyori.adventure.text.format.NamedTextColor;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public class CircleTeam {

    private final String id;
    private final String displayName;
    private final NamedTextColor color;
    private final Set<UUID> members = new LinkedHashSet<>();
    private final Set<UUID> alive = new LinkedHashSet<>();

    public CircleTeam(String id, String displayName, NamedTextColor color) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public NamedTextColor getColor() {
        return color;
    }

    public Set<UUID> getMembers() {
        return members;
    }

    public void addMember(UUID uuid) {
        members.add(uuid);
        alive.add(uuid);
    }

    public void removeMember(UUID uuid) {
        members.remove(uuid);
        alive.remove(uuid);
    }

    public void eliminate(UUID uuid) {
        alive.remove(uuid);
    }

    public void reviveAll() {
        alive.clear();
        alive.addAll(members);
    }

    public boolean isAlive(UUID uuid) {
        return alive.contains(uuid);
    }

    public int getAliveCount() {
        return alive.size();
    }

    /**
     * Alive members that are currently connected. Used by the win condition so a team whose
     * players all disconnected mid-match doesn't keep the match hanging forever.
     */
    public int getOnlineAliveCount() {
        int count = 0;
        for (UUID uuid : alive) {
            if (org.bukkit.Bukkit.getPlayer(uuid) != null) {
                count++;
            }
        }
        return count;
    }

    /** Connected members regardless of alive status - shown on the sidebar while WAITING. */
    public int getOnlineMemberCount() {
        int count = 0;
        for (UUID uuid : members) {
            if (org.bukkit.Bukkit.getPlayer(uuid) != null) {
                count++;
            }
        }
        return count;
    }

    public boolean hasOnlineMember() {
        for (UUID uuid : members) {
            if (org.bukkit.Bukkit.getPlayer(uuid) != null) {
                return true;
            }
        }
        return false;
    }
}
