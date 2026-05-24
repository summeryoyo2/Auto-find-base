package com.zerooii.oii.mode;

/**
 * Available operation modes.
 *
 * Both modes perform auto-walk + auto-mine.
 * FIND_BASE additionally scans for target blocks.
 */
public enum GameMode {
    BUILDER("Builder v1", "Auto-walk + Auto-mine only"),
    BUILDER_V2("Builder v2", "Auto-walk + Auto-mine + Auto-correct"),
    BUILDER_V3("Builder v3", "Auto-walk + Auto-place + Auto-correct"),
    FIND_BASE("Find Base v1", "Auto-walk + Auto-mine + Block Scanner"),
    FIND_BASE_V2("Find Base v2", "Auto-walk + Auto-mine + Block Scanner + Smart Avoidance");

    private final String displayName;
    private final String description;

    GameMode(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
