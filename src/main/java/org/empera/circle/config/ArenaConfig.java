package org.empera.circle.config;

public class ArenaConfig {

    private final String name;
    private String schematicFile;
    private LocationConfig origin;

    public ArenaConfig(String name) {
        this.name = name;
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
