package com.mcaorigins.compat;

import com.mcaorigins.config.McaOriginsConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class McaOriginsConfigScreen {
    private McaOriginsConfigScreen() {
    }

    public static Screen create(Screen parent) {
        McaOriginsConfig config = McaOriginsConfig.get();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.translatable("config.mca_origins.title"))
                .setSavingRunnable(McaOriginsConfig::save);

        ConfigEntryBuilder entryBuilder = builder.entryBuilder();

        // Category 1: Inheritance
        ConfigCategory inheritance = builder.getOrCreateCategory(
                Text.translatable("config.mca_origins.category.inheritance"));

        inheritance.addEntry(entryBuilder
                .startIntSlider(
                        Text.translatable("config.mca_origins.option.originInheritanceChance"),
                        (int) Math.round(config.originInheritanceChance),
                        0,
                        100)
                .setDefaultValue(50)
                .setTextGetter(val -> Text.literal(val + "%"))
                .setTooltip(Text.translatable("config.mca_origins.option.originInheritanceChance.tooltip"))
                .setSaveConsumer(val -> config.originInheritanceChance = val)
                .build());

        inheritance.addEntry(entryBuilder
                .startIntSlider(
                        Text.translatable("config.mca_origins.option.powerInheritanceChance"),
                        (int) Math.round(config.powerInheritanceChance),
                        0,
                        100)
                .setDefaultValue(50)
                .setTextGetter(val -> Text.literal(val + "%"))
                .setTooltip(Text.translatable("config.mca_origins.option.powerInheritanceChance.tooltip"))
                .setSaveConsumer(val -> config.powerInheritanceChance = val)
                .build());

        inheritance.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.allowSecondGenInheritance"),
                        config.allowSecondGenInheritance)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.allowSecondGenInheritance.tooltip"))
                .setSaveConsumer(val -> config.allowSecondGenInheritance = val)
                .build());

        inheritance.addEntry(entryBuilder
                .startEnumSelector(
                        Text.translatable("config.mca_origins.option.twoOriginParentsMode"),
                        McaOriginsConfig.TwoParentsMode.class,
                        config.twoOriginParentsMode)
                .setDefaultValue(McaOriginsConfig.TwoParentsMode.SINGLE_PARENT)
                .setEnumNameProvider(mode -> Text.translatable(
                        "config.mca_origins.enum.twoOriginParentsMode." + mode.name().toLowerCase()))
                .setTooltip(Text.translatable("config.mca_origins.option.twoOriginParentsMode.tooltip"))
                .setSaveConsumer(val -> config.twoOriginParentsMode = val)
                .build());

        inheritance.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.enableEnderianTallStature"),
                        config.enableEnderianTallStature)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.enableEnderianTallStature.tooltip"))
                .setSaveConsumer(val -> config.enableEnderianTallStature = val)
                .build());

        // Category 2: NPC Powers & Gameplay
        ConfigCategory gameplay = builder.getOrCreateCategory(
                Text.translatable("config.mca_origins.category.gameplay"));

        gameplay.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.enableNpcActivePowers"),
                        config.enableNpcActivePowers)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.enableNpcActivePowers.tooltip"))
                .setSaveConsumer(val -> config.enableNpcActivePowers = val)
                .build());

        gameplay.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.enableIdleOriginBehaviors"),
                        config.enableIdleOriginBehaviors)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.enableIdleOriginBehaviors.tooltip"))
                .setSaveConsumer(val -> config.enableIdleOriginBehaviors = val)
                .build());

        gameplay.addEntry(entryBuilder
                .startIntSlider(
                        Text.translatable("config.mca_origins.option.ambientTeleportIntervalSeconds"),
                        config.ambientTeleportIntervalSeconds,
                        3,
                        60)
                .setDefaultValue(10)
                .setTextGetter(val -> Text.literal(val + "s"))
                .setTooltip(Text.translatable("config.mca_origins.option.ambientTeleportIntervalSeconds.tooltip"))
                .setSaveConsumer(val -> config.ambientTeleportIntervalSeconds = val)
                .build());

        gameplay.addEntry(entryBuilder
                .startDoubleField(
                        Text.translatable("config.mca_origins.option.npcActivePowerCooldownMultiplier"),
                        config.npcActivePowerCooldownMultiplier)
                .setDefaultValue(1.5)
                .setMin(0.25)
                .setMax(10.0)
                .setTooltip(Text.translatable("config.mca_origins.option.npcActivePowerCooldownMultiplier.tooltip"))
                .setSaveConsumer(val -> config.npcActivePowerCooldownMultiplier = val)
                .build());

        gameplay.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.protectChildrenFromLethalOriginHazards"),
                        config.protectChildrenFromLethalOriginHazards)
                .setDefaultValue(false)
                .setTooltip(Text.translatable("config.mca_origins.option.protectChildrenFromLethalOriginHazards.tooltip"))
                .setSaveConsumer(val -> config.protectChildrenFromLethalOriginHazards = val)
                .build());

        gameplay.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.disableMcaDestinyTeleportation"),
                        config.disableMcaDestinyTeleportation)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.disableMcaDestinyTeleportation.tooltip"))
                .setSaveConsumer(val -> config.disableMcaDestinyTeleportation = val)
                .build());

        // Category 3: Display & UI
        ConfigCategory display = builder.getOrCreateCategory(
                Text.translatable("config.mca_origins.category.display"));

        display.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.enableOriginVisualEffects"),
                        config.enableOriginVisualEffects)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.enableOriginVisualEffects.tooltip"))
                .setSaveConsumer(val -> config.enableOriginVisualEffects = val)
                .build());

        display.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.announceInheritanceInChat"),
                        config.announceInheritanceInChat)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.announceInheritanceInChat.tooltip"))
                .setSaveConsumer(val -> config.announceInheritanceInChat = val)
                .build());

        display.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.showOriginOnBabyTooltip"),
                        config.showOriginOnBabyTooltip)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.showOriginOnBabyTooltip.tooltip"))
                .setSaveConsumer(val -> config.showOriginOnBabyTooltip = val)
                .build());

        display.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.showOriginInInteractScreen"),
                        config.showOriginInInteractScreen)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.showOriginInInteractScreen.tooltip"))
                .setSaveConsumer(val -> config.showOriginInInteractScreen = val)
                .build());

        display.addEntry(entryBuilder
                .startBooleanToggle(
                        Text.translatable("config.mca_origins.option.showMissingPowersInTooltip"),
                        config.showMissingPowersInTooltip)
                .setDefaultValue(true)
                .setTooltip(Text.translatable("config.mca_origins.option.showMissingPowersInTooltip.tooltip"))
                .setSaveConsumer(val -> config.showMissingPowersInTooltip = val)
                .build());

        return builder.build();
    }
}
