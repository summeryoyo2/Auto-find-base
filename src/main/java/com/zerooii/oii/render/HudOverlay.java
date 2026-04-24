package com.zerooii.oii.render;

import com.zerooii.oii.OiiClient;
import com.zerooii.oii.action.AutoMiner;
import com.zerooii.oii.action.AutoMover;
import com.zerooii.oii.config.OiiConfig;
import com.zerooii.oii.mode.GameMode;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/**
 * Pro-style HUD overlay with dark panel background and accent colors.
 *
 * Shows in both modes when auto is enabled.
 * Line 1: [0ii] Mode | Walk: ON | Mine: ON | playtime (Find Base only)
 * Line 2: discord.gg/YprKvJ7z7z (gray)
 */
public class HudOverlay implements HudRenderCallback {

    // Dark theme colors
    private static final int COLOR_ACCENT = 0xFFB44DFF;
    private static final int COLOR_ON = 0xFF4DFF91;
    private static final int COLOR_OFF = 0xFFFF4D6A;
    private static final int COLOR_LABEL = 0xFFCCCCCC;
    private static final int COLOR_MODE = 0xFF7DF0FF;
    private static final int COLOR_BG = 0xCC141420;
    private static final int COLOR_TIME = 0xFFFFD54F;
    private static final int COLOR_DISCORD = 0xFF888888;

    @Override
    public void onHudRender(DrawContext ctx, RenderTickCounter rtc) {
        OiiConfig config = OiiConfig.getInstance();
        GameMode mode = config.getActiveMode();

        // Show HUD: always if Find Base mode, or when auto is enabled in any mode
        if (!OiiClient.isAutoEnabled() && mode != GameMode.FIND_BASE) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;

        TextRenderer tr = client.textRenderer;

        // Build line 1: [0ii] Mode | Walk: ON/OFF | Mine: ON/OFF
        String title = "[0ii] ";
        String modeName = mode.getDisplayName() + " | ";
        String walkLabel = "Walk: ";
        String walkStatus = AutoMover.isEnabled() ? "ON" : "OFF";
        String sep = " | ";
        String mineLabel = "Mine: ";
        String mineStatus = AutoMiner.isEnabled() ? "ON" : "OFF";

        // Playtime only in Find Base mode
        String timeLabel = "";
        if (mode == GameMode.FIND_BASE) {
            timeLabel = " | " + OiiClient.getPlaytimeFormatted();
        }

        String fullLine = title + modeName + walkLabel + walkStatus + sep + mineLabel + mineStatus + timeLabel;
        int totalWidth = tr.getWidth(fullLine);
        int x = 4, y = 4;

        // Line 2: Discord
        String discordText = "discord.gg/YprKvJ7z7z";
        int discordWidth = tr.getWidth(discordText);
        int maxWidth = Math.max(totalWidth, discordWidth);

        // Dark panel background (covers both lines)
        int panelBottom = y + 24; // 2 lines
        ctx.fill(x - 2, y - 3, x + maxWidth + 6, panelBottom, COLOR_BG);
        // Top accent line
        ctx.fill(x - 2, y - 3, x + maxWidth + 6, y - 1, COLOR_ACCENT);

        // === Line 1 ===
        int cx = x;
        ctx.drawText(tr, title, cx, y, COLOR_ACCENT, true);
        cx += tr.getWidth(title);
        ctx.drawText(tr, modeName, cx, y, COLOR_MODE, true);
        cx += tr.getWidth(modeName);
        ctx.drawText(tr, walkLabel, cx, y, COLOR_LABEL, true);
        cx += tr.getWidth(walkLabel);
        ctx.drawText(tr, walkStatus, cx, y, AutoMover.isEnabled() ? COLOR_ON : COLOR_OFF, true);
        cx += tr.getWidth(walkStatus);
        ctx.drawText(tr, sep, cx, y, COLOR_LABEL, true);
        cx += tr.getWidth(sep);
        ctx.drawText(tr, mineLabel, cx, y, COLOR_LABEL, true);
        cx += tr.getWidth(mineLabel);
        ctx.drawText(tr, mineStatus, cx, y, AutoMiner.isEnabled() ? COLOR_ON : COLOR_OFF, true);

        // Playtime (Find Base mode only)
        if (mode == GameMode.FIND_BASE) {
            cx += tr.getWidth(mineStatus);
            ctx.drawText(tr, " | ", cx, y, COLOR_LABEL, true);
            cx += tr.getWidth(" | ");
            ctx.drawText(tr, OiiClient.getPlaytimeFormatted(), cx, y, COLOR_TIME, true);
        }

        // === Line 2: Discord ===
        int y2 = y + 12;
        ctx.drawText(tr, discordText, x, y2, COLOR_DISCORD, false);
    }

    public static void register() {
        HudRenderCallback.EVENT.register(new HudOverlay());
    }
}
