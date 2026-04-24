package com.zerooii.oii.render;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.toast.Toast;
import net.minecraft.client.toast.ToastManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public class BlockAlertToast implements Toast {

    private static final long DISPLAY_TIME = 5000L;
    private final String title;
    private final String subtitle;
    private final ItemStack icon;
    private long startTime = -1;
    private Toast.Visibility visibility = Toast.Visibility.SHOW;

    public BlockAlertToast(String title, String subtitle, ItemStack icon) {
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
    }

    @Override
    public Toast.Visibility getVisibility() { return this.visibility; }

    @Override
    public void update(ToastManager manager, long time) {
        if (this.startTime == -1) this.startTime = time;
        long elapsed = time - this.startTime;
        this.visibility = elapsed >= DISPLAY_TIME ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public void draw(DrawContext context, TextRenderer textRenderer, long startTime) {
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED,
            Identifier.ofVanilla("toast/advancement"), 0, 0, getWidth(), getHeight());
        context.drawItem(icon, 8, 8);
        context.drawText(textRenderer, Text.literal(title), 30, 7, 0xFFFFFF55, true);
        context.drawText(textRenderer, Text.literal(subtitle), 30, 18, 0xFFFFFFFF, true);
    }

    @Override public int getWidth() { return 200; }
    @Override public int getHeight() { return 32; }

    public static void showBlockFound(String blockName, BlockPos pos, Block block) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        String t = "Found ! " + blockName;
        String s = "At " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
        ItemStack icon;
        try {
            icon = new ItemStack(block.asItem());
            if (icon.isEmpty()) icon = new ItemStack(Items.CHEST);
        } catch (Exception e) { icon = new ItemStack(Items.CHEST); }
        ItemStack finalIcon = icon;
        client.execute(() -> client.getToastManager().add(new BlockAlertToast(t, s, finalIcon)));
    }

    public static void showBaseFound(BlockPos pos) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        String t = "Found base???";
        String s = "At " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
        client.execute(() -> client.getToastManager().add(
            new BlockAlertToast(t, s, new ItemStack(Items.NETHER_STAR))));
    }
}
