package com.zerooii.oii.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * Mod Menu integration providing a Cloth Config settings screen.
 * Settings: scan range, Discord webhook, user ID, toast toggle.
 */
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return this::createConfigScreen;
    }

    private Screen createConfigScreen(Screen parent) {
        OiiConfig config = OiiConfig.getInstance();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.literal("0ii v1.5.2 Settings"))
                .setSavingRunnable(config::save);

        ConfigEntryBuilder entryBuilder = builder.entryBuilder();

        // ===== GENERAL =====
        ConfigCategory general = builder.getOrCreateCategory(Text.literal("General"));

        general.addEntry(entryBuilder.startIntField(
                Text.literal("Scan Range (blocks)"), config.scanRange)
                .setDefaultValue(500)
                .setMin(100)
                .setMax(1000)
                .setTooltip(Text.literal("Maximum distance to scan for blocks (limited by render distance)"))
                .setSaveConsumer(v -> config.scanRange = v)
                .build());

        general.addEntry(entryBuilder.startBooleanToggle(
                Text.literal("Toast Alerts"), config.toastEnabled)
                .setDefaultValue(true)
                .setTooltip(Text.literal("Show achievement-style toast when blocks are found"))
                .setSaveConsumer(v -> config.toastEnabled = v)
                .build());

        // ===== DISCORD =====
        ConfigCategory discord = builder.getOrCreateCategory(Text.literal("Discord"));

        discord.addEntry(entryBuilder.startBooleanToggle(
                Text.literal("Discord Webhook Enabled"), config.discordEnabled)
                .setDefaultValue(false)
                .setTooltip(Text.literal("Send Discord webhook when a base is detected"))
                .setSaveConsumer(v -> config.discordEnabled = v)
                .build());

        discord.addEntry(entryBuilder.startStrField(
                Text.literal("Webhook URL"), config.discordWebhookUrl)
                .setDefaultValue("")
                .setTooltip(Text.literal("Discord webhook URL for base alerts"))
                .setSaveConsumer(v -> config.discordWebhookUrl = v)
                .build());

        discord.addEntry(entryBuilder.startStrField(
                Text.literal("Discord User ID"), config.discordUserId)
                .setDefaultValue("")
                .setTooltip(Text.literal("Your Discord user ID for @mention in alerts"))
                .setSaveConsumer(v -> config.discordUserId = v)
                .build());

        return builder.build();
    }
}
