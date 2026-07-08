package org.empera.circle.config;

public class ArenaConfig {

    /**
     * Optional world-border shrink settings; when absent the border feature is disabled for
     * the arena. Sizes are full border diameters, times in seconds.
     */
    public record BorderConfig(double centerX, double centerZ, double initialSize, double finalSize,
                               int shrinkDelaySeconds, int shrinkDurationSeconds) {
    }

    private final String name;
    private String schematicFile;
    private LocationConfig origin;
    private BorderConfig border;

    public ArenaConfig(String name) {
        this.name = name;
    }

    public BorderConfig getBorder() {
        return border;
    }

    public void setBorder(BorderConfig border) {
        this.border = border;
    }

    public String getName() {
        return name;
    }

    public String getSchematicFile() {
        return schematicFile;
    }

    public void setSchematicFile(String schematicFile) {
        this.schematicFile = schematicFile;
    }

    public LocationConfig getOrigin() {
        return origin;
    }

    public void setOrigin(LocationConfig origin) {
        this.origin = origin;
    }

    public boolean isReady() {
        return schematicFile != null && origin != null;
    }
}
