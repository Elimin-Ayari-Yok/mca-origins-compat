package com.mcaorigins.inheritance;

import com.mcaorigins.config.McaOriginsConfig;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Pure, dependency-free inheritance probability roller.
 * Cleanly separated from Origins/MCA runtime classes for deterministic testing.
 */
public final class OriginInheritanceRoller {
    /**
     * Technical hidden helper powers that only exist to make a primary power function properly.
     * Instead of rolling independently, they follow whether their primary power was inherited.
     */
    public static final Map<Identifier, Identifier> HELPER_TO_PRIMARY_POWER = Map.of(
            Identifier.of("origins", "phantomize_overlay"), Identifier.of("origins", "phantomize"),
            Identifier.of("origins", "phantomize_callback"), Identifier.of("origins", "phantomize"),
            Identifier.of("origins", "strong_arms_break_speed"), Identifier.of("origins", "strong_arms")
    );

    private OriginInheritanceRoller() {
    }

    public record ParentOriginProfile(
            Identifier originId,
            List<Identifier> rollablePowers,
            boolean nonHuman
    ) {
        public static ParentOriginProfile human() {
            return new ParentOriginProfile(OriginInheritanceData.HUMAN_ORIGIN_ID, List.of(), false);
        }
    }

    public static boolean isTechnicalHelperPower(Identifier powerId) {
        return HELPER_TO_PRIMARY_POWER.containsKey(powerId);
    }

    /**
     * Pure, deterministic-given-Random inheritance roll logic.
     *
     * Rules (with default 50% / 50% config):
     * - Each non-human parent has an independent {@code originInheritanceChance}% chance to pass their Origin race.
     * - If the child does NOT inherit a non-human Origin race, they are Human with no Origin powers.
     * - If the child DOES inherit a non-human Origin race, EACH individual power/trait (advantage or disadvantage)
     *   in that Origin is independently rolled with {@code powerInheritanceChance}% chance.
     */
    public static OriginInheritanceData rollInheritance(
            @Nullable ParentOriginProfile mother,
            @Nullable ParentOriginProfile father,
            McaOriginsConfig config,
            Random random
    ) {
        boolean motherNonHuman = mother != null && mother.nonHuman();
        boolean fatherNonHuman = father != null && father.nonHuman();

        if (!motherNonHuman && !fatherNonHuman) {
            return OriginInheritanceData.human();
        }

        double originChance = config.originInheritanceChance;
        double powerChance = config.powerInheritanceChance;

        if (motherNonHuman && !fatherNonHuman) {
            if (!rollPercent(random, originChance)) {
                return OriginInheritanceData.human();
            }
            return rollPowersForSingleOrigin(mother.originId(), mother.rollablePowers(), powerChance, random);
        }

        if (!motherNonHuman) {
            if (!rollPercent(random, originChance)) {
                return OriginInheritanceData.human();
            }
            return rollPowersForSingleOrigin(father.originId(), father.rollablePowers(), powerChance, random);
        }

        // Both parents have non-human Origins
        boolean motherPassed = rollPercent(random, originChance);
        boolean fatherPassed = rollPercent(random, originChance);

        if (!motherPassed && !fatherPassed) {
            return OriginInheritanceData.human();
        }
        if (motherPassed && !fatherPassed) {
            return rollPowersForSingleOrigin(mother.originId(), mother.rollablePowers(), powerChance, random);
        }
        if (!motherPassed) {
            return rollPowersForSingleOrigin(father.originId(), father.rollablePowers(), powerChance, random);
        }

        // Both parents passed their Origin roll
        if (config.twoOriginParentsMode == McaOriginsConfig.TwoParentsMode.HYBRID
                && !mother.originId().equals(father.originId())) {
            boolean motherPrimary = random.nextBoolean();
            Identifier primaryId = motherPrimary ? mother.originId() : father.originId();
            Identifier secondaryId = motherPrimary ? father.originId() : mother.originId();

            Set<Identifier> combinedPowers = new LinkedHashSet<>();
            combinedPowers.addAll(mother.rollablePowers());
            combinedPowers.addAll(father.rollablePowers());

            return rollPowers(primaryId, secondaryId, new ArrayList<>(combinedPowers), powerChance, random);
        }

        ParentOriginProfile chosen = random.nextBoolean() ? mother : father;
        return rollPowersForSingleOrigin(chosen.originId(), chosen.rollablePowers(), powerChance, random);
    }

    public static OriginInheritanceData rollPowersForSingleOrigin(
            Identifier originId,
            List<Identifier> candidatePowers,
            double powerChance,
            Random random
    ) {
        return rollPowers(originId, null, candidatePowers, powerChance, random);
    }

    private static OriginInheritanceData rollPowers(
            Identifier primaryOriginId,
            @Nullable Identifier secondaryOriginId,
            List<Identifier> candidatePowers,
            double powerChance,
            Random random
    ) {
        Set<Identifier> inherited = new LinkedHashSet<>();
        Set<Identifier> rejected = new LinkedHashSet<>();
        List<Identifier> deferredHelpers = new ArrayList<>();

        for (Identifier powerId : candidatePowers) {
            if (powerId == null) {
                continue;
            }
            if (HELPER_TO_PRIMARY_POWER.containsKey(powerId)) {
                deferredHelpers.add(powerId);
                continue;
            }
            if (rollPercent(random, powerChance)) {
                inherited.add(powerId);
            } else {
                rejected.add(powerId);
            }
        }

        for (Identifier helperId : deferredHelpers) {
            Identifier primaryPowerId = HELPER_TO_PRIMARY_POWER.get(helperId);
            if (primaryPowerId != null && inherited.contains(primaryPowerId)) {
                inherited.add(helperId);
            }
        }

        return new OriginInheritanceData(
                true,
                primaryOriginId,
                secondaryOriginId,
                new ArrayList<>(inherited),
                new ArrayList<>(rejected)
        );
    }

    private static boolean rollPercent(Random random, double percentChance) {
        if (percentChance <= 0.0) {
            return false;
        }
        if (percentChance >= 100.0) {
            return true;
        }
        return (random.nextDouble() * 100.0) < percentChance;
    }
}
