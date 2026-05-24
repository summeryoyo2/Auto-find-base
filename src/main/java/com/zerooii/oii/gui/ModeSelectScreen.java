package com.zerooii.oii.gui;

import com.zerooii.oii.OiiClient;
import com.zerooii.oii.config.OiiConfig;
import com.zerooii.oii.mode.GameMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/**
 * Pro-style mode selection GUI with dark theme panels,
 * gradient accents, hover animations, and card-style mode buttons.
 *
 * Inspired by modern client UIs — fully custom rendered.
 */
public class ModeSelectScreen extends Screen {

    private final Screen parent;

    // Animation state
    private float openAnimation = 0f;
    private float hoverBuilderAnim = 0f;
    private float hoverBuilderV2Anim = 0f;
    private float hoverBuilderV3Anim = 0f;
    private float hoverFindBaseAnim = 0f;
    private float hoverFindBaseV2Anim = 0f;
    private float hoverDoneAnim = 0f;

    // Layout constants
    private static final int PANEL_WIDTH = 280;
    private static final int PANEL_HEIGHT = 370;
    private static final int CARD_HEIGHT = 44;
    private static final int CARD_MARGIN = 6;
    private static final int DONE_HEIGHT = 26;

    // Colors — dark theme with purple accent
    private static final int BG_OVERLAY = 0xB0000000;
    private static final int PANEL_BG = 0xF0141420;
    private static final int PANEL_BORDER = 0xFF2A2A40;
    private static final int CARD_BG = 0xFF1C1C2E;
    private static final int CARD_HOVER = 0xFF252540;
    private static final int CARD_ACTIVE = 0xFF2E2E50;
    private static final int ACCENT_PRIMARY = 0xFFB44DFF;
    private static final int ACCENT_SECONDARY = 0xFF7B2FCC;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFFAAAAAA;
    private static final int TEXT_MUTED = 0xFF666680;
    private static final int ACTIVE_INDICATOR = 0xFF4DFF91;
    private static final int DONE_BG = 0xFF1E1E32;
    private static final int DONE_HOVER = 0xFF2E2E4A;
    private static final int TITLE_GRADIENT_START = 0xFFD06AFF;

    public ModeSelectScreen(Screen parent) {
        super(Text.literal("Auto find base by 0ii"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        openAnimation = Math.min(1.0f, openAnimation + delta * 0.15f);
        float ease = easeOutCubic(openAnimation);

        TextRenderer tr = this.textRenderer;
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        int panelX = centerX - PANEL_WIDTH / 2;
        int panelY = (int)(centerY - PANEL_HEIGHT / 2 + (1 - ease) * 20);

        // Fullscreen dark overlay
        ctx.fill(0, 0, this.width, this.height, BG_OVERLAY);

        // Main panel
        int panelAlpha = (int)(ease * 240);
        int panelColor = (panelAlpha << 24) | (PANEL_BG & 0x00FFFFFF);
        ctx.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, panelColor);
        drawBorder(ctx, panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT, PANEL_BORDER);

        // Top accent gradient bar
        ctx.fill(panelX, panelY, panelX + PANEL_WIDTH / 2, panelY + 2, ACCENT_PRIMARY);
        ctx.fill(panelX + PANEL_WIDTH / 2, panelY, panelX + PANEL_WIDTH, panelY + 2, ACCENT_SECONDARY);

        // Title
        int titleY = panelY + 14;
        String titleText = "Auto find base";
        String titleBy = " by ";
        String titleName = "0ii";
        int fullTitleWidth = tr.getWidth(titleText + titleBy + titleName);
        int titleStartX = centerX - fullTitleWidth / 2;
        ctx.drawText(tr, titleText, titleStartX, titleY, TEXT_PRIMARY, true);
        ctx.drawText(tr, titleBy, titleStartX + tr.getWidth(titleText), titleY, TEXT_MUTED, false);
        ctx.drawText(tr, titleName, titleStartX + tr.getWidth(titleText + titleBy), titleY, TITLE_GRADIENT_START, true);

        // Version badge
        String versionText = "v1.8.0";
        int versionX = titleStartX + fullTitleWidth + 4;
        ctx.fill(versionX - 1, titleY - 1, versionX + tr.getWidth(versionText) + 3, titleY + 10, ACCENT_SECONDARY);
        ctx.drawText(tr, versionText, versionX + 1, titleY, TEXT_PRIMARY, false);

        // Subtitle
        String subtitle = "Select Mode";
        ctx.drawText(tr, subtitle, centerX - tr.getWidth(subtitle) / 2, titleY + 14, TEXT_MUTED, false);

        // === Mode Cards ===
        OiiConfig config = OiiConfig.getInstance();
        GameMode currentMode = config.getActiveMode();
        int cardsStartY = titleY + 34;
        int cardW = PANEL_WIDTH - CARD_MARGIN * 2;
        int cardX = panelX + CARD_MARGIN;

        // 1) Builder v1
        boolean b1Active = currentMode == GameMode.BUILDER;
        boolean b1Hover = isInRect(mouseX, mouseY, cardX, cardsStartY, cardW, CARD_HEIGHT);
        hoverBuilderAnim = lerp(hoverBuilderAnim, b1Hover ? 1f : 0f, delta * 0.3f);
        drawModeCard(ctx, tr, cardX, cardsStartY, cardW, CARD_HEIGHT,
            "Builder v1", "Auto-walk + Auto-mine",
            "\u26CF", b1Active, hoverBuilderAnim);

        // 2) Builder v2
        int y2 = cardsStartY + CARD_HEIGHT + 6;
        boolean b2Active = currentMode == GameMode.BUILDER_V2;
        boolean b2Hover = isInRect(mouseX, mouseY, cardX, y2, cardW, CARD_HEIGHT);
        hoverBuilderV2Anim = lerp(hoverBuilderV2Anim, b2Hover ? 1f : 0f, delta * 0.3f);
        drawModeCard(ctx, tr, cardX, y2, cardW, CARD_HEIGHT,
            "Builder v2", "Auto-walk + Auto-mine + Auto-correct",
            "\u2726", b2Active, hoverBuilderV2Anim);

        // 3) Builder v3
        int y3 = y2 + CARD_HEIGHT + 6;
        boolean b3Active = currentMode == GameMode.BUILDER_V3;
        boolean b3Hover = isInRect(mouseX, mouseY, cardX, y3, cardW, CARD_HEIGHT);
        hoverBuilderV3Anim = lerp(hoverBuilderV3Anim, b3Hover ? 1f : 0f, delta * 0.3f);
        drawModeCard(ctx, tr, cardX, y3, cardW, CARD_HEIGHT,
            "Builder v3", "Auto-walk + Auto-place + Auto-correct",
            "\u25A3", b3Active, hoverBuilderV3Anim);

        // 4) Find Base v1
        int y4 = y3 + CARD_HEIGHT + 6;
        boolean fbActive = currentMode == GameMode.FIND_BASE;
        boolean fbHover = isInRect(mouseX, mouseY, cardX, y4, cardW, CARD_HEIGHT);
        hoverFindBaseAnim = lerp(hoverFindBaseAnim, fbHover ? 1f : 0f, delta * 0.3f);
        drawModeCard(ctx, tr, cardX, y4, cardW, CARD_HEIGHT,
            "Find Base v1", "Auto-walk + Auto-mine + Scanner",
            "\u25C8", fbActive, hoverFindBaseAnim);

        // 5) Find Base v2
        int y5 = y4 + CARD_HEIGHT + 6;
        boolean fb2Active = currentMode == GameMode.FIND_BASE_V2;
        boolean fb2Hover = isInRect(mouseX, mouseY, cardX, y5, cardW, CARD_HEIGHT);
        hoverFindBaseV2Anim = lerp(hoverFindBaseV2Anim, fb2Hover ? 1f : 0f, delta * 0.3f);
        drawModeCard(ctx, tr, cardX, y5, cardW, CARD_HEIGHT,
            "Find Base v2", "Scanner + Lava/Hole Avoidance",
            "\u2666", fb2Active, hoverFindBaseV2Anim);

        // Active status
        int statusY = y5 + CARD_HEIGHT + 12;
        String statusLabel = "Active: ";
        String statusMode = currentMode.getDisplayName();
        int statusTotalWidth = tr.getWidth(statusLabel) + tr.getWidth(statusMode);
        int statusX = centerX - statusTotalWidth / 2;
        ctx.drawText(tr, statusLabel, statusX, statusY, TEXT_MUTED, false);
        ctx.drawText(tr, statusMode, statusX + tr.getWidth(statusLabel), statusY, ACTIVE_INDICATOR, true);

        // Done button
        int doneY = statusY + 18;
        int doneW = PANEL_WIDTH - CARD_MARGIN * 2;
        int doneX = panelX + CARD_MARGIN;
        boolean doneHovered = isInRect(mouseX, mouseY, doneX, doneY, doneW, DONE_HEIGHT);
        hoverDoneAnim = lerp(hoverDoneAnim, doneHovered ? 1f : 0f, delta * 0.3f);
        drawDoneButton(ctx, tr, doneX, doneY, doneW, DONE_HEIGHT, hoverDoneAnim);

        // Watermark
        String watermark = "Press [\\] to open";
        ctx.drawText(tr, watermark, centerX - tr.getWidth(watermark) / 2,
            panelY + PANEL_HEIGHT - 12, TEXT_MUTED, false);
    }

    private void drawModeCard(DrawContext ctx, TextRenderer tr,
                               int x, int y, int w, int h,
                               String name, String desc, String icon,
                               boolean active, float hoverAnim) {
        int bg = lerpColor(CARD_BG, CARD_HOVER, hoverAnim);
        if (active) bg = CARD_ACTIVE;
        ctx.fill(x, y, x + w, y + h, bg);

        if (active) ctx.fill(x, y, x + 3, y + h, ACCENT_PRIMARY);

        if (hoverAnim > 0.01f) {
            int borderAlpha = (int)(hoverAnim * 100);
            int borderColor = (borderAlpha << 24) | (ACCENT_PRIMARY & 0x00FFFFFF);
            drawBorder(ctx, x, y, w, h, borderColor);
        }
        if (active) drawBorder(ctx, x, y, w, h, ACCENT_PRIMARY);

        int iconX = x + (active ? 12 : 10);
        int iconY = y + h / 2 - 5;
        ctx.drawText(tr, icon, iconX, iconY, active ? ACCENT_PRIMARY : TEXT_MUTED, true);

        int textX = iconX + 16;
        int nameY = y + 10;
        ctx.drawText(tr, name, textX, nameY, active ? TEXT_PRIMARY : TEXT_SECONDARY, true);
        ctx.drawText(tr, desc, textX, nameY + 14, TEXT_MUTED, false);

        if (active) {
            String badge = "ACTIVE";
            int badgeW = tr.getWidth(badge) + 6;
            int badgeX = x + w - badgeW - 8;
            int badgeY = y + h / 2 - 5;
            ctx.fill(badgeX, badgeY - 1, badgeX + badgeW, badgeY + 10, ACTIVE_INDICATOR);
            ctx.drawText(tr, badge, badgeX + 3, badgeY, 0xFF0A0A14, false);
        }
    }

    private void drawDoneButton(DrawContext ctx, TextRenderer tr,
                                 int x, int y, int w, int h, float hoverAnim) {
        int bg = lerpColor(DONE_BG, DONE_HOVER, hoverAnim);
        ctx.fill(x, y, x + w, y + h, bg);

        if (hoverAnim > 0.01f) {
            int accentAlpha = (int)(hoverAnim * 180);
            int accentL = (accentAlpha << 24) | (ACCENT_PRIMARY & 0x00FFFFFF);
            int accentR = (accentAlpha << 24) | (ACCENT_SECONDARY & 0x00FFFFFF);
            ctx.fill(x, y + h - 2, x + w / 2, y + h, accentL);
            ctx.fill(x + w / 2, y + h - 2, x + w, y + h, accentR);
        }

        drawBorder(ctx, x, y, w, h, lerpColor(PANEL_BORDER, ACCENT_PRIMARY, hoverAnim * 0.5f));
        String text = "Done";
        int textColor = lerpColor(TEXT_SECONDARY, TEXT_PRIMARY, hoverAnim);
        ctx.drawText(tr, text, x + w / 2 - tr.getWidth(text) / 2, y + h / 2 - 4, textColor, true);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        if (button != 0) return super.mouseClicked(click, doubled);

        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int panelX = centerX - PANEL_WIDTH / 2;
        int panelY = centerY - PANEL_HEIGHT / 2;

        OiiConfig config = OiiConfig.getInstance();
        int cardsStartY = panelY + 14 + 34;
        int cardW = PANEL_WIDTH - CARD_MARGIN * 2;
        int cardX = panelX + CARD_MARGIN;

        // Builder v1
        if (isInRect((int) mouseX, (int) mouseY, cardX, cardsStartY, cardW, CARD_HEIGHT)) {
            config.setActiveMode(GameMode.BUILDER);
            OiiClient.onModeChange(GameMode.BUILDER);
            return true;
        }

        // Builder v2
        int y2 = cardsStartY + CARD_HEIGHT + 6;
        if (isInRect((int) mouseX, (int) mouseY, cardX, y2, cardW, CARD_HEIGHT)) {
            config.setActiveMode(GameMode.BUILDER_V2);
            OiiClient.onModeChange(GameMode.BUILDER_V2);
            return true;
        }

        // Builder v3
        int y3 = y2 + CARD_HEIGHT + 6;
        if (isInRect((int) mouseX, (int) mouseY, cardX, y3, cardW, CARD_HEIGHT)) {
            config.setActiveMode(GameMode.BUILDER_V3);
            OiiClient.onModeChange(GameMode.BUILDER_V3);
            return true;
        }

        // Find Base v1
        int y4 = y3 + CARD_HEIGHT + 6;
        if (isInRect((int) mouseX, (int) mouseY, cardX, y4, cardW, CARD_HEIGHT)) {
            config.setActiveMode(GameMode.FIND_BASE);
            OiiClient.onModeChange(GameMode.FIND_BASE);
            return true;
        }

        // Find Base v2
        int y5 = y4 + CARD_HEIGHT + 6;
        if (isInRect((int) mouseX, (int) mouseY, cardX, y5, cardW, CARD_HEIGHT)) {
            config.setActiveMode(GameMode.FIND_BASE_V2);
            OiiClient.onModeChange(GameMode.FIND_BASE_V2);
            return true;
        }

        // Done button
        int statusY = y5 + CARD_HEIGHT + 12;
        int doneY = statusY + 18;
        if (isInRect((int) mouseX, (int) mouseY, cardX, doneY, cardW, DONE_HEIGHT)) {
            close();
            return true;
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // === Utility methods ===

    private boolean isInRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void drawBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    private float lerp(float current, float target, float speed) {
        return current + (target - current) * Math.min(speed, 1.0f);
    }

    private int lerpColor(int from, int to, float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        int fA = (from >> 24) & 0xFF, fR = (from >> 16) & 0xFF, fG = (from >> 8) & 0xFF, fB = from & 0xFF;
        int tA = (to >> 24) & 0xFF, tR = (to >> 16) & 0xFF, tG = (to >> 8) & 0xFF, tB = to & 0xFF;
        int a = (int)(fA + (tA - fA) * t);
        int r = (int)(fR + (tR - fR) * t);
        int g = (int)(fG + (tG - fG) * t);
        int b = (int)(fB + (tB - fB) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private float easeOutCubic(float x) {
        return 1 - (1 - x) * (1 - x) * (1 - x);
    }
}
