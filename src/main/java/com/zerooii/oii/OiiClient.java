package com.zerooii.oii;

import com.zerooii.oii.action.AutoCorrector;
import com.zerooii.oii.action.AutoMiner;
import com.zerooii.oii.action.AutoMover;
import com.zerooii.oii.action.SmartAvoider;
import com.zerooii.oii.action.AutoPlacer;
import com.zerooii.oii.config.OiiConfig;
import com.zerooii.oii.gui.ModeSelectScreen;
import com.zerooii.oii.mode.GameMode;
import com.zerooii.oii.render.HudOverlay;
import com.zerooii.oii.scanner.BlockScanner;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 0ii v1.8.0 - Main client mod initializer.
 *
 * Two modes (both include auto-walk + auto-mine):
 * - Builder: Just auto-walk + auto-mine
 * - Find Base v1: Auto-walk + auto-mine + block scanning
 *
 * Keybinds:
 * - H: Toggle auto-mode ON/OFF
 * - \: Open mode selection GUI
 */
public class OiiClient implements ClientModInitializer {

    public static final String MOD_ID = "oii";
    public static final Logger LOGGER = LoggerFactory.getLogger("0ii");

    // Keybindings
    private static KeyBinding TOGGLE_AUTO;
    private static KeyBinding OPEN_MODE_GUI;

    // State
    private static boolean autoEnabled = false;
    private static BlockScanner blockScanner;

    // Playtime tracking (in ticks, 20 ticks = 1 second)
    private static long playtimeTicks = 0;

    public static boolean isAutoEnabled() {
        return autoEnabled;
    }

    public static BlockScanner getBlockScanner() {
        return blockScanner;
    }

    /**
     * Get the formatted playtime string (e.g. "5m 23s").
     */
    public static String getPlaytimeFormatted() {
        long totalSeconds = playtimeTicks / 20;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        if (hours > 0) {
            return hours + "h " + minutes + "m " + seconds + "s";
        } else if (minutes > 0) {
            return minutes + "m " + seconds + "s";
        } else {
            return seconds + "s";
        }
    }

    /**
     * Called when mode is changed from the GUI.
     */
    public static void onModeChange(GameMode newMode) {
        LOGGER.info("[0ii] Mode changed to: {}", newMode.getDisplayName());

        // Reset scanner when switching modes
        if (blockScanner != null) {
            blockScanner.reset();
        }
    }

    @Override
    public void onInitializeClient() {
        LOGGER.info("[0ii] Initializing v1.8.0...");

        // Load config
        OiiConfig.getInstance();

        // Initialize block scanner
        blockScanner = new BlockScanner();

        // Create category ONCE and reuse for both keybindings
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, MOD_ID));

        TOGGLE_AUTO = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.oii.toggle_auto",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            category
        ));

        OPEN_MODE_GUI = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.oii.open_mode_gui",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_BACKSLASH, // \ key
            category
        ));

        // Register tick handler
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Handle toggle keybind
            while (TOGGLE_AUTO.wasPressed()) {
                autoEnabled = !autoEnabled;

                if (autoEnabled) {
                    OiiConfig cfg = OiiConfig.getInstance();
                    GameMode activeMode = cfg.getActiveMode();
                    AutoMover.setEnabled(true);
                    // v3 uses auto-place instead of auto-mine
                    AutoMiner.setEnabled(activeMode != GameMode.BUILDER_V3);
                    AutoPlacer.setEnabled(activeMode == GameMode.BUILDER_V3);
                    // Enable auto-correct in Builder v2 & v3
                    AutoCorrector.setEnabled(
                        activeMode == GameMode.BUILDER_V2 || activeMode == GameMode.BUILDER_V3);
                    // Enable smart avoider in Find Base v2
                    SmartAvoider.setEnabled(activeMode == GameMode.FIND_BASE_V2);
                    // Reset playtime when toggling ON
                    playtimeTicks = 0;
                } else {
                    AutoMover.setEnabled(false);
                    AutoMiner.setEnabled(false);
                    AutoPlacer.setEnabled(false);
                    AutoCorrector.setEnabled(false);
                    SmartAvoider.setEnabled(false);
                    // Playtime stops counting (frozen at current value)
                }

                // Show status on action bar
                if (client.player != null) {
                    OiiConfig config = OiiConfig.getInstance();
                    GameMode mode = config.getActiveMode();
                    client.player.sendMessage(
                        Text.literal("[0ii] ")
                            .formatted(Formatting.LIGHT_PURPLE)
                            .append(Text.literal(mode.getDisplayName() + ": ")
                                .formatted(Formatting.GRAY))
                            .append(Text.literal(autoEnabled ? "ON" : "OFF")
                                .formatted(autoEnabled ? Formatting.GREEN : Formatting.RED)),
                        true
                    );
                }
            }

            // Handle mode GUI keybind
            while (OPEN_MODE_GUI.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ModeSelectScreen(null));
                }
            }

            // Execute auto-actions if enabled
            if (autoEnabled) {
                // Increment playtime
                playtimeTicks++;

                OiiConfig config = OiiConfig.getInstance();
                GameMode activeMode = config.getActiveMode();

                // Smart Avoider for Find Base v2
                if (activeMode == GameMode.FIND_BASE_V2) {
                    SmartAvoider.tick(client);
                }

                // All modes do auto-walk
                AutoMover.tick(client);

                // v3 uses auto-place, others use auto-mine
                if (activeMode == GameMode.BUILDER_V3) {
                    AutoPlacer.tick(client);
                } else {
                    AutoMiner.tick(client);
                }

                // Builder v2 & v3 auto-correct position
                if (activeMode == GameMode.BUILDER_V2 || activeMode == GameMode.BUILDER_V3) {
                    AutoCorrector.tick(client);
                }

                // Find Base mode additionally scans for blocks
                if (activeMode == GameMode.FIND_BASE || activeMode == GameMode.FIND_BASE_V2) {
                    blockScanner.tick(client);
                }
            }
        });

        // Register HUD overlay
        HudOverlay.register();

        // Clean up on disconnect
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
            (handler, mc) -> {
                autoEnabled = false;
                AutoMover.setEnabled(false);
                AutoMiner.setEnabled(false);
                AutoPlacer.setEnabled(false);
                AutoCorrector.setEnabled(false);
                SmartAvoider.setEnabled(false);
                blockScanner.reset();
                playtimeTicks = 0;
                LOGGER.info("[0ii] Disconnected - reset all.");
            }
        );

        LOGGER.info("[0ii] v1.8.0 Ready! H=Toggle, \\=Mode Select");
    }
}
