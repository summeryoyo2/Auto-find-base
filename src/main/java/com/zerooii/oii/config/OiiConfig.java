package com.zerooii.oii.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.zerooii.oii.mode.GameMode;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuration for 0ii mod.
 * Stored as JSON in the Fabric config directory.
 */
public class OiiConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("0ii.json");

    private static OiiConfig INSTANCE;

    // General
    public String activeMode = GameMode.BUILDER.name();
    public int scanRange = 500;

    // Discord
    public boolean discordEnabled = false;
    public String discordWebhookUrl = "";
    public String discordUserId = "";

    // Alerts
    public boolean toastEnabled = true;

    public static OiiConfig getInstance() {
        if (INSTANCE == null) {
            INSTANCE = load();
        }
        return INSTANCE;
    }

    public GameMode getActiveMode() {
        try {
            return GameMode.valueOf(activeMode);
        } catch (IllegalArgumentException e) {
            return GameMode.BUILDER;
        }
    }

    public void setActiveMode(GameMode mode) {
        this.activeMode = mode.name();
        save();
    }

    public static OiiConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                OiiConfig config = GSON.fromJson(json, OiiConfig.class);
                if (config != null) {
                    INSTANCE = config;
                    return config;
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        INSTANCE = new OiiConfig();
        INSTANCE.save();
        return INSTANCE;
    }

    public void save() {
        try {
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
