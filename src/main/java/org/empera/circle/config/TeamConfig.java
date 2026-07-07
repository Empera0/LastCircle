package org.empera.circle.config;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;

import java.util.LinkedHashSet;
import java.util.Set;

public class TeamConfig {

    private final String id;
    private String displayName;
    private NamedTextColor color = NamedTextColor.WHITE;
    private final Set<Material> colorBlocks = new LinkedHashSet<>();
    private LocationConfig spawn;

    public TeamConfig(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public NamedTextColor getColor() {
        return color;
    }

    public void setColor(NamedTextColor color) {
        this.color = color;
    }

    public Set<Material> getColorBlocks() {
        return colorBlocks;
    }

    public LocationConfig getSpawn() {
        return spawn;
    }

    public void setSpawn(LocationConfig spawn) {
        this.spawn = spawn;
    }
}
