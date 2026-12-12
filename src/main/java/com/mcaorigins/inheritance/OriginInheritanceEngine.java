package com.mcaorigins.inheritance;

import com.mcaorigins.McaOriginsMod;
import com.mcaorigins.component.McaOriginsComponents;
import com.mcaorigins.component.VillagerOriginHolder;
import com.mcaorigins.config.McaOriginsConfig;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerManager;
import io.github.apace100.apoli.power.type.AttributePowerType;
import io.github.apace100.apoli.power.type.ConditionedAttributePowerType;
import io.github.apace100.origins.component.OriginComponent;
import io.github.apace100.origins.origin.Origin;
import io.github.apace100.origins.origin.OriginLayer;
import io.github.apace100.origins.origin.OriginManager;
import io.github.apace100.origins.registry.ModComponents;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

public final class OriginInheritanceEngine {
    public static final Identifier PRIMARY_ORIGIN_LAYER_ID = Identifier.of("origins", "origin");

    /**
     * Hidden vanilla Origins powers that don't ship with their own translation keys in Origins.
     * We provide clean EN/TR names under mca_origins so raw translation keys never appear in UI/chat.
     */
    private static final Set<Identifier> CUSTOM_NAMED_HIDDEN_POWERS = Set.of(
            Identifier.of("origins", "damage_from_potions"),
            Identifier.of("origins", "damage_from_snowballs"),
            Identifier.of("origins", "ender_particles"),
            Identifier.of("origins", "flame_particles"),
            Identifier.of("origins", "aquatic"),
            Identifier.of("origins", "arthropod"),
            Identifier.of("origins", "air_from_potions"),
            Identifier.of("origins", "conduit_power_on_land"),
            Identifier.of("origins", "strong_arms_break_speed")
    );

    private OriginInheritanceEngine() {
    }

    /**
     * Reads OriginInheritanceData reliably from vanilla DataTracker first, falling back to CCA.
     */
    public static OriginInheritanceData getVillagerData(@Nullable VillagerEntityMCA villager) {
        if (villager == null) {
            return OriginInheritanceData.uninitialized();
        }
        if (villager instanceof VillagerOriginHolder holder) {
            OriginInheritanceData tracked = holder.mcaOrigins$getOriginData();
            if (tracked != null && tracked.isInitialized()) {
                return tracked;
            }
        }
        return McaOriginsComponents.VILLAGER_ORIGIN.get(villager).getData();
    }

    public static OriginInheritanceData rollPowersForSingleOrigin(
            Identifier originId,
            List<Identifier> candidatePowers,
            double powerChance,
            Random random
    ) {
        return OriginInheritanceRoller.rollPowersForSingleOrigin(originId, candidatePowers, powerChance, random);
    }

    /**
     * Extracts the parent's Origin profile from a PlayerEntity or VillagerEntityMCA.
     */
    public static OriginInheritanceRoller.ParentOriginProfile extractParentProfile(
            @Nullable Entity parent,
            McaOriginsConfig config
    ) {
        if (parent == null) {
            return OriginInheritanceRoller.ParentOriginProfile.human();
        }

        if (parent instanceof PlayerEntity player) {
            Optional<Origin> originOpt = getPrimaryNonHumanOrigin(player);
            if (originOpt.isEmpty()) {
                return OriginInheritanceRoller.ParentOriginProfile.human();
            }
            Origin origin = originOpt.get();
            List<Identifier> powers = buildRollablePowerList(origin, config);
            return new OriginInheritanceRoller.ParentOriginProfile(origin.getId(), powers, true);
        }

        if (parent instanceof VillagerEntityMCA villager) {
            if (!config.allowSecondGenInheritance) {
                return OriginInheritanceRoller.ParentOriginProfile.human();
            }
            OriginInheritanceData data = getVillagerData(villager);
            if (!data.isInitialized() || data.isHuman()) {
                return OriginInheritanceRoller.ParentOriginProfile.human();
            }
            return new OriginInheritanceRoller.ParentOriginProfile(data.getOriginId(), data.getInheritedPowers(), true);
        }

        return OriginInheritanceRoller.ParentOriginProfile.human();
    }

    public static Optional<Origin> getPrimaryNonHumanOrigin(PlayerEntity player) {
        OriginComponent component = ModComponents.ORIGIN.getNullable(player);
        if (component == null) {
            return Optional.empty();
        }

        Map<OriginLayer, Origin> origins = component.getOrigins();
        if (origins == null || origins.isEmpty()) {
            return Optional.empty();
        }

        for (Map.Entry<OriginLayer, Origin> entry : origins.entrySet()) {
            OriginLayer layer = entry.getKey();
            Origin origin = entry.getValue();
            if (layer != null && PRIMARY_ORIGIN_LAYER_ID.equals(layer.getId()) && isNonHumanOrigin(origin)) {
                return Optional.of(origin);
            }
        }

        for (Map.Entry<OriginLayer, Origin> entry : origins.entrySet()) {
            OriginLayer layer = entry.getKey();
            Origin origin = entry.getValue();
            if (layer != null && layer.isEnabled() && isNonHumanOrigin(origin)) {
                return Optional.of(origin);
            }
        }

        return Optional.empty();
    }

    public static boolean isNonHumanOrigin(@Nullable Origin origin) {
        if (origin == null || origin == Origin.EMPTY || origin == Origin.RANDOM) {
            return false;
        }
        Identifier id = origin.getId();
        return id != null && !OriginInheritanceData.HUMAN_ORIGIN_ID.equals(id);
    }

    public static List<Identifier> buildRollablePowerList(Origin origin, McaOriginsConfig config) {
        Set<Identifier> powers = new LinkedHashSet<>();
        boolean hasScalePower = false;

        for (Power power : origin.getPowers()) {
            if (power == null || power.getId() == null) {
                continue;
            }
            powers.add(power.getId());
            if (isScaleModifyingPower(power)) {
                hasScalePower = true;
            }
        }

        if (config.enableEnderianTallStature
                && OriginInheritanceData.ENDERIAN_ORIGIN_ID.equals(origin.getId())
                && !hasScalePower
                && PowerManager.contains(OriginInheritanceData.ENDERIAN_TALL_STATURE_POWER_ID)) {
            powers.add(OriginInheritanceData.ENDERIAN_TALL_STATURE_POWER_ID);
        }

        return new ArrayList<>(powers);
    }

    private static boolean isScaleModifyingPower(Power power) {
        if (power.getId() != null && power.getId().getPath().contains("scale")) {
            return true;
        }
        if (power.getType() instanceof AttributePowerType || power.getType() instanceof ConditionedAttributePowerType) {
            String desc = power.getId() != null ? power.getId().getPath() : "";
            return desc.contains("tall") || desc.contains("height") || desc.contains("size");
        }
        return false;
    }

    /**
     * Rolls Origin & powers for a child from two parent entities using a deterministic seed + salt.
     */
    public static OriginInheritanceData rollForParents(@Nullable Entity mother, @Nullable Entity father, long seed) {
        McaOriginsConfig config = McaOriginsConfig.get();
        OriginInheritanceRoller.ParentOriginProfile motherProfile = extractParentProfile(mother, config);
        OriginInheritanceRoller.ParentOriginProfile fatherProfile = extractParentProfile(father, config);

        Random random = new Random(seed ^ 0x5EED_CAFE_BABA_1234L);
        return OriginInheritanceRoller.rollInheritance(motherProfile, fatherProfile, config, random);
    }

    /**
     * Applies stored OriginInheritanceData to a VillagerEntityMCA:
     * updates DataTracker + CCA component, grants all rolled Apoli powers, and syncs to clients.
     */
    public static void applyToVillager(VillagerEntityMCA villager, OriginInheritanceData data) {
        if (villager == null || data == null || !data.isInitialized()) {
            return;
        }

        if (villager instanceof VillagerOriginHolder holder) {
            holder.mcaOrigins$setOriginData(data);
        }
        McaOriginsComponents.VILLAGER_ORIGIN.get(villager).setData(data);

        PowerHolderComponent.revokeAllPowersFromSource(villager, McaOriginsMod.POWER_SOURCE_ID, false);

        for (Identifier powerId : data.getInheritedPowers()) {
            PowerManager.getOptional(powerId).ifPresentOrElse(
                    power -> PowerHolderComponent.grantPower(villager, power, McaOriginsMod.POWER_SOURCE_ID, false),
                    () -> McaOriginsMod.LOGGER.warn("Could not find Apoli power {} to grant to villager {}",
                            powerId, villager.getUuid())
            );
        }

        PowerHolderComponent.sync(villager);
        villager.calculateDimensions();
    }

    /**
     * Periodically ensures TrackedData, CCA, and Apoli PowerHolderComponent stay in sync
     * (recovering cleanly if another mod such as Carry On or Villager Editor stripped CCA NBT).
     * Also heals legacy Enderian children who retained the generic.scale Tall Stature modifier
     * from v1.0.0/v1.1.0 after CCA data was cleared.
     */
    public static void ensureSyncedAndHeal(VillagerEntityMCA villager) {
        if (villager == null || villager.getWorld().isClient) {
            return;
        }

        OriginInheritanceData tracked = (villager instanceof VillagerOriginHolder h)
                ? h.mcaOrigins$getOriginData()
                : OriginInheritanceData.uninitialized();
        OriginInheritanceData cca = McaOriginsComponents.VILLAGER_ORIGIN.get(villager).getData();

        OriginInheritanceData active = tracked.isInitialized() ? tracked : cca;

        // Legacy self-healing: if an Enderian child kept the Tall Stature scale modifier
        // when CCA was wiped in an older version, restore their Enderian Origin data cleanly.
        if (!active.isInitialized()) {
            EntityAttributeInstance scaleAttr = villager.getAttributeInstance(EntityAttributes.GENERIC_SCALE);
            if (scaleAttr != null && scaleAttr.hasModifier(OriginInheritanceData.ENDERIAN_TALL_STATURE_POWER_ID)) {
                List<Identifier> recoveredInherited = List.of(
                        Identifier.of("origins", "throw_ender_pearl"),
                        Identifier.of("origins", "ender_particles"),
                        Identifier.of("origins", "extra_reach"),
                        OriginInheritanceData.ENDERIAN_TALL_STATURE_POWER_ID
                );
                List<Identifier> recoveredRejected = List.of(
                        Identifier.of("origins", "water_vulnerability"),
                        Identifier.of("origins", "pumpkin_hate"),
                        Identifier.of("origins", "damage_from_potions")
                );
                OriginInheritanceData recovered = new OriginInheritanceData(
                        true,
                        OriginInheritanceData.ENDERIAN_ORIGIN_ID,
                        null,
                        recoveredInherited,
                        recoveredRejected
                );
                McaOriginsMod.LOGGER.info("Auto-recovered Enderian Origin data for villager {}", villager.getName().getString());
                applyToVillager(villager, recovered);
                return;
            }
            return;
        }

        // Mirror TrackedData <-> CCA if either side lagged behind
        if (!tracked.isInitialized() && villager instanceof VillagerOriginHolder holder) {
            holder.mcaOrigins$setOriginData(active);
        }
        if (!cca.isInitialized()) {
            McaOriginsComponents.VILLAGER_ORIGIN.get(villager).setData(active);
        }

        // Re-grant Apoli powers if PowerHolderComponent lost them
        PowerHolderComponent holder = PowerHolderComponent.getNullable(villager);
        if (holder != null && !active.getInheritedPowers().isEmpty()) {
            List<Power> existing = holder.getPowersFromSource(McaOriginsMod.POWER_SOURCE_ID);
            if (existing.size() < active.getInheritedPowers().size()) {
                for (Identifier powerId : active.getInheritedPowers()) {
                    PowerManager.getOptional(powerId).ifPresent(power -> {
                        if (!holder.hasPower(power, McaOriginsMod.POWER_SOURCE_ID)) {
                            PowerHolderComponent.grantPower(villager, power, McaOriginsMod.POWER_SOURCE_ID, false);
                        }
                    });
                }
                PowerHolderComponent.sync(villager);
            }
        }
    }

    public static Text getOriginDisplayName(Identifier originId) {
        Optional<Origin> originOpt = OriginManager.getOptional(originId);
        if (originOpt.isPresent()) {
            return originOpt.get().getName();
        }
        return Text.translatable("origin." + originId.getNamespace() + "." + originId.getPath() + ".name");
    }

    public static Text getPowerDisplayName(Identifier powerId) {
        if (CUSTOM_NAMED_HIDDEN_POWERS.contains(powerId)) {
            return Text.translatableWithFallback(
                    "power.mca_origins.compat." + powerId.getPath() + ".name",
                    prettifyPowerId(powerId)
            );
        }
        Optional<Power> powerOpt = PowerManager.getOptional(powerId);
        if (powerOpt.isPresent()) {
            Text rawName = powerOpt.get().getName();
            if (rawName.getContent() instanceof TranslatableTextContent tc
                    && tc.getFallback() == null
                    && !Language.getInstance().hasTranslation(tc.getKey())) {
                return Text.translatableWithFallback(tc.getKey(), prettifyPowerId(powerId));
            }
            return rawName;
        }
        return Text.translatableWithFallback(
                "power." + powerId.getNamespace() + "." + powerId.getPath() + ".name",
                prettifyPowerId(powerId)
        );
    }

    private static String prettifyPowerId(Identifier powerId) {
        String path = powerId.getPath();
        int slash = path.lastIndexOf('/');
        if (slash >= 0 && slash + 1 < path.length()) {
            path = path.substring(slash + 1);
        }
        String[] parts = path.split("[_-]+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1));
            }
        }
        return sb.isEmpty() ? powerId.toString() : sb.toString();
    }

    public static boolean isTechnicalHelperPower(Identifier powerId) {
        return OriginInheritanceRoller.isTechnicalHelperPower(powerId);
    }

    public static void announceBirthToPlayer(ServerPlayerEntity player, VillagerEntityMCA child, OriginInheritanceData data) {
        if (!McaOriginsConfig.get().announceInheritanceInChat || !data.isInitialized()) {
            return;
        }

        Text originText = formatOriginHeader(data);
        List<Identifier> visiblePowers = data.getInheritedPowers().stream()
                .filter(id -> !isTechnicalHelperPower(id))
                .toList();

        if (data.isHuman()) {
            player.sendMessage(
                    Text.translatable("chat.mca_origins.child_human", child.getDisplayName(), originText)
                            .formatted(Formatting.GRAY),
                    false
            );
            return;
        }

        if (visiblePowers.isEmpty()) {
            player.sendMessage(
                    Text.translatable("chat.mca_origins.child_origin_no_powers", child.getDisplayName(), originText)
                            .formatted(Formatting.AQUA),
                    false
            );
            return;
        }

        MutableText powerList = Text.empty();
        for (int i = 0; i < visiblePowers.size(); i++) {
            if (i > 0) {
                powerList.append(Text.literal(", ").formatted(Formatting.GRAY));
            }
            powerList.append(getPowerDisplayName(visiblePowers.get(i)).copy().formatted(Formatting.GREEN));
        }

        player.sendMessage(
                Text.translatable("chat.mca_origins.child_origin_with_powers",
                                child.getDisplayName(), originText, powerList)
                        .formatted(Formatting.AQUA),
                false
        );
    }

    public static MutableText formatOriginHeader(OriginInheritanceData data) {
        MutableText primary = getOriginDisplayName(data.getOriginId()).copy().formatted(Formatting.LIGHT_PURPLE);
        if (data.isHybrid() && data.getSecondaryOriginId() != null) {
            primary.append(Text.literal(" / ").formatted(Formatting.GRAY))
                    .append(getOriginDisplayName(data.getSecondaryOriginId()).copy().formatted(Formatting.LIGHT_PURPLE));
        }
        return primary;
    }
}
