package com.mcaorigins.inheritance;

import com.mcaorigins.config.McaOriginsConfig;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class OriginInheritanceEngineTest {

    private static final Identifier ENDERIAN = Identifier.of("origins", "enderian");
    private static final Identifier BLAZEBORN = Identifier.of("origins", "blazeborn");
    private static final Identifier TELEPORT = Identifier.of("origins", "throw_ender_pearl");
    private static final Identifier WATER_VULN = Identifier.of("origins", "water_vulnerability");
    private static final Identifier TALL = Identifier.of("mca_origins", "enderian_tall_stature");
    private static final Identifier FIRE_IMMUNITY = Identifier.of("origins", "fire_immunity");

    @Test
    void defaultFiftyPercentOriginAndPerPowerDistribution() {
        McaOriginsConfig config = new McaOriginsConfig(); // 50% / 50% defaults
        var mother = new OriginInheritanceRoller.ParentOriginProfile(
                ENDERIAN,
                List.of(TELEPORT, WATER_VULN, TALL),
                true
        );
        var father = OriginInheritanceRoller.ParentOriginProfile.human();

        Random rng = new Random(42L);
        int trials = 10_000;
        int enderianCount = 0;
        int teleportCount = 0;
        int waterVulnCount = 0;
        int tallCount = 0;
        int partialInheritanceCount = 0;

        for (int i = 0; i < trials; i++) {
            OriginInheritanceData result = OriginInheritanceRoller.rollInheritance(mother, father, config, rng);
            assertTrue(result.isInitialized());

            if (result.isHuman()) {
                assertTrue(result.getInheritedPowers().isEmpty());
                assertTrue(result.getRejectedPowers().isEmpty());
            } else {
                assertEquals(ENDERIAN, result.getOriginId());
                enderianCount++;
                if (result.hasInheritedPower(TELEPORT)) teleportCount++;
                if (result.hasInheritedPower(WATER_VULN)) waterVulnCount++;
                if (result.hasInheritedPower(TALL)) tallCount++;
                if (!result.getInheritedPowers().isEmpty() && !result.getRejectedPowers().isEmpty()) {
                    partialInheritanceCount++;
                }
                assertEquals(3, result.getInheritedPowers().size() + result.getRejectedPowers().size());
            }
        }

        double originRate = (double) enderianCount / trials;
        double tpRateAmongEnderian = (double) teleportCount / enderianCount;
        double waterRateAmongEnderian = (double) waterVulnCount / enderianCount;
        double tallRateAmongEnderian = (double) tallCount / enderianCount;

        assertEquals(0.50, originRate, 0.03, "Origin inheritance rate should be ~50%");
        assertEquals(0.50, tpRateAmongEnderian, 0.03, "Teleport rate among Enderians should be ~50%");
        assertEquals(0.50, waterRateAmongEnderian, 0.03, "Water vulnerability rate among Enderians should be ~50%");
        assertEquals(0.50, tallRateAmongEnderian, 0.03, "Tall stature rate among Enderians should be ~50%");
        assertTrue(partialInheritanceCount > 3000, "Partial power inheritance should occur frequently");
    }

    @Test
    void zeroAndHundredPercentExtremes() {
        var mother = new OriginInheritanceRoller.ParentOriginProfile(ENDERIAN, List.of(TELEPORT, WATER_VULN), true);
        var father = OriginInheritanceRoller.ParentOriginProfile.human();

        McaOriginsConfig zero = new McaOriginsConfig();
        zero.originInheritanceChance = 0.0;
        zero.powerInheritanceChance = 100.0;
        OriginInheritanceData resZero = OriginInheritanceRoller.rollInheritance(mother, father, zero, new Random(1L));
        assertTrue(resZero.isHuman());

        McaOriginsConfig hundredOriginZeroPower = new McaOriginsConfig();
        hundredOriginZeroPower.originInheritanceChance = 100.0;
        hundredOriginZeroPower.powerInheritanceChance = 0.0;
        OriginInheritanceData resNoPowers = OriginInheritanceRoller.rollInheritance(mother, father, hundredOriginZeroPower, new Random(1L));
        assertEquals(ENDERIAN, resNoPowers.getOriginId());
        assertTrue(resNoPowers.getInheritedPowers().isEmpty());
        assertEquals(2, resNoPowers.getRejectedPowers().size());

        McaOriginsConfig allHundred = new McaOriginsConfig();
        allHundred.originInheritanceChance = 100.0;
        allHundred.powerInheritanceChance = 100.0;
        OriginInheritanceData resAll = OriginInheritanceRoller.rollInheritance(mother, father, allHundred, new Random(1L));
        assertEquals(ENDERIAN, resAll.getOriginId());
        assertEquals(List.of(TELEPORT, WATER_VULN), resAll.getInheritedPowers());
        assertTrue(resAll.getRejectedPowers().isEmpty());
    }

    @Test
    void hybridModeCombinesBothParentsPowers() {
        McaOriginsConfig config = new McaOriginsConfig();
        config.originInheritanceChance = 100.0;
        config.powerInheritanceChance = 100.0;
        config.twoOriginParentsMode = McaOriginsConfig.TwoParentsMode.HYBRID;

        var mother = new OriginInheritanceRoller.ParentOriginProfile(ENDERIAN, List.of(TELEPORT), true);
        var father = new OriginInheritanceRoller.ParentOriginProfile(BLAZEBORN, List.of(FIRE_IMMUNITY), true);

        OriginInheritanceData res = OriginInheritanceRoller.rollInheritance(mother, father, config, new Random(7L));
        assertTrue(res.isHybrid());
        assertTrue(res.hasInheritedPower(TELEPORT));
        assertTrue(res.hasInheritedPower(FIRE_IMMUNITY));
    }

    @Test
    void technicalHelperPowersFollowPrimaryPower() {
        Identifier phantomize = Identifier.of("origins", "phantomize");
        Identifier overlay = Identifier.of("origins", "phantomize_overlay");
        Identifier callback = Identifier.of("origins", "phantomize_callback");

        McaOriginsConfig config = new McaOriginsConfig();
        config.originInheritanceChance = 100.0;
        config.powerInheritanceChance = 50.0;

        var parent = new OriginInheritanceRoller.ParentOriginProfile(
                Identifier.of("origins", "phantom"),
                List.of(phantomize, overlay, callback),
                true
        );

        Random rng = new Random(123L);
        for (int i = 0; i < 100; i++) {
            OriginInheritanceData res = OriginInheritanceRoller.rollInheritance(
                    parent, OriginInheritanceRoller.ParentOriginProfile.human(), config, rng);
            boolean hasMain = res.hasInheritedPower(phantomize);
            assertEquals(hasMain, res.hasInheritedPower(overlay));
            assertEquals(hasMain, res.hasInheritedPower(callback));
            assertFalse(res.getRejectedPowers().contains(overlay));
            assertFalse(res.getRejectedPowers().contains(callback));
        }
    }

    @Test
    void nbtSerializationRoundTrip() {
        OriginInheritanceData original = new OriginInheritanceData(
                true,
                ENDERIAN,
                BLAZEBORN,
                List.of(TELEPORT, TALL),
                List.of(WATER_VULN)
        );
        NbtCompound parentNbt = new NbtCompound();
        OriginInheritanceData.writeIntoParentNbt(parentNbt, original);

        OriginInheritanceData restored = OriginInheritanceData.readFromParentNbt(parentNbt);
        assertNotNull(restored);
        assertTrue(restored.isInitialized());
        assertEquals(ENDERIAN, restored.getOriginId());
        assertEquals(BLAZEBORN, restored.getSecondaryOriginId());
        assertEquals(List.of(TELEPORT, TALL), restored.getInheritedPowers());
        assertEquals(List.of(WATER_VULN), restored.getRejectedPowers());
    }
}
