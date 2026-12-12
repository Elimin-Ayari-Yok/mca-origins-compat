package com.mcaorigins.client;

import com.mcaorigins.config.McaOriginsConfig;
import com.mcaorigins.inheritance.OriginInheritanceData;
import com.mcaorigins.inheritance.OriginInheritanceEngine;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * Client-side visual effects rendered around MCA children based on their inherited Origin
 * and individual Origin powers (Enderman pink/purple glow, Blazeborn flames, etc.).
 */
public final class OriginVisualEffects {
    private static final Identifier ENDER_PARTICLES = Identifier.of("origins", "ender_particles");
    private static final Identifier THROW_ENDER_PEARL = Identifier.of("origins", "throw_ender_pearl");
    private static final Identifier WATER_VULNERABILITY = Identifier.of("origins", "water_vulnerability");
    private static final Identifier FLAME_PARTICLES = Identifier.of("origins", "flame_particles");
    private static final Identifier BURNING_WRATH = Identifier.of("origins", "burning_wrath");
    private static final Identifier WATER_BREATHING = Identifier.of("origins", "water_breathing");
    private static final Identifier SWIM_SPEED = Identifier.of("origins", "swim_speed");
    private static final Identifier PHANTOMIZE = Identifier.of("origins", "phantomize");
    private static final Identifier TRANSLUCENT = Identifier.of("origins", "translucent");
    private static final Identifier SLOW_FALLING = Identifier.of("origins", "slow_falling");
    private static final Identifier TAILWIND = Identifier.of("origins", "tailwind");
    private static final Identifier ELYTRA = Identifier.of("origins", "elytra");
    private static final Identifier LAUNCH_INTO_AIR = Identifier.of("origins", "launch_into_air");
    private static final Identifier CLIMBING = Identifier.of("origins", "climbing");
    private static final Identifier NATURAL_ARMOR = Identifier.of("origins", "natural_armor");
    private static final Identifier SPRINT_JUMP = Identifier.of("origins", "sprint_jump");
    private static final Identifier SCARE_CREEPERS = Identifier.of("origins", "scare_creepers");

    private OriginVisualEffects() {
    }

    public static void tickClient(VillagerEntityMCA villager) {
        World world = villager.getWorld();
        if (!world.isClient || !villager.isAlive() || !McaOriginsConfig.get().enableOriginVisualEffects) {
            return;
        }

        OriginInheritanceData data = OriginInheritanceEngine.getVillagerData(villager);
        if (!data.isInitialized() || data.isHuman()) {
            return;
        }

        Random rand = villager.getRandom();
        double width = Math.max(0.6, villager.getWidth());
        double height = Math.max(1.0, villager.getHeight());

        // 1. Enderian: iconic Enderman pink/purple portal shimmer ONLY if Ender Particles was inherited!
        if (data.hasInheritedPower(ENDER_PARTICLES)) {
            for (int i = 0; i < 2; i++) {
                double px = villager.getX() + (rand.nextDouble() - 0.5) * (width * 1.4);
                double py = villager.getY() + rand.nextDouble() * height - 0.15;
                double pz = villager.getZ() + (rand.nextDouble() - 0.5) * (width * 1.4);
                double vx = (rand.nextDouble() - 0.5) * 1.4;
                double vy = -rand.nextDouble() * 0.6;
                double vz = (rand.nextDouble() - 0.5) * 1.4;
                world.addParticle(ParticleTypes.PORTAL, px, py, pz, vx, vy, vz);
            }
        }

        // Extra subtle reverse-portal sparkle ONLY when they possess Teleportation
        if (data.hasInheritedPower(THROW_ENDER_PEARL) && villager.age % 6 == 0) {
            spawnAroundBody(world, villager, rand, width, height, ParticleTypes.REVERSE_PORTAL, 0.02);
        }

        // 2. Blazeborn: warm flickering flames ONLY if Flame Particles was inherited!
        if (data.hasInheritedPower(FLAME_PARTICLES)) {
            if (villager.age % 2 == 0) {
                double px = villager.getX() + (rand.nextDouble() - 0.5) * (width * 1.25);
                double py = villager.getY() + 0.25 + rand.nextDouble() * (height * 0.75);
                double pz = villager.getZ() + (rand.nextDouble() - 0.5) * (width * 1.25);
                world.addParticle(ParticleTypes.FLAME, px, py, pz, 0.0, 0.025, 0.0);
            }
            if (villager.age % 8 == 0) {
                spawnAroundBody(world, villager, rand, width, height, ParticleTypes.SMOKE, 0.015);
            }
        } else if (data.hasInheritedPower(BURNING_WRATH) && villager.isOnFire() && villager.age % 4 == 0) {
            spawnAroundBody(world, villager, rand, width, height, ParticleTypes.SMOKE, 0.02);
        }

        // 3. Water Vulnerability sizzle/steam when wet or in rain
        if (data.hasInheritedPower(WATER_VULNERABILITY) && villager.isTouchingWaterOrRain() && villager.age % 3 == 0) {
            spawnAroundBody(world, villager, rand, width, height, ParticleTypes.SMOKE, 0.04);
        }

        // 4. Merling: water droplets on land, bubble trail underwater (only when water powers inherited)
        if (data.hasInheritedPower(WATER_BREATHING) || data.hasInheritedPower(SWIM_SPEED)) {
            if (villager.isSubmergedInWater()) {
                if (villager.age % 3 == 0) {
                    spawnAroundBody(world, villager, rand, width, height, ParticleTypes.BUBBLE, 0.05);
                }
            } else if (villager.age % 7 == 0) {
                spawnAroundBody(world, villager, rand, width, height, ParticleTypes.FALLING_WATER, 0.0);
            }
        }

        // 5. Phantom: ghostly wisps (only when Phantomize or Translucent inherited)
        if (data.hasInheritedPower(PHANTOMIZE) || data.hasInheritedPower(TRANSLUCENT)) {
            if (villager.age % 4 == 0) {
                spawnAroundBody(world, villager, rand, width, height, ParticleTypes.MYCELIUM, 0.02);
            }
            if (villager.isInvisible() && villager.age % 3 == 0) {
                spawnAroundBody(world, villager, rand, width, height, ParticleTypes.SOUL, 0.02);
            }
        }

        // 6. Avian: airy cloud wisps when falling (Slow Falling) or moving briskly (Tailwind)
        boolean falling = !villager.isOnGround() && villager.getVelocity().y < -0.05;
        if (data.hasInheritedPower(SLOW_FALLING) && falling && villager.age % 2 == 0) {
            world.addParticle(ParticleTypes.CLOUD,
                    villager.getX() + (rand.nextDouble() - 0.5) * 0.5,
                    villager.getY() + 0.1,
                    villager.getZ() + (rand.nextDouble() - 0.5) * 0.5,
                    0.0, 0.01, 0.0);
        } else if (data.hasInheritedPower(TAILWIND) && villager.age % 12 == 0) {
            spawnAroundBody(world, villager, rand, width, height, ParticleTypes.WHITE_ASH, 0.01);
        }

        // 7. Elytrian: shoulder/wing airy sparkles (only when Elytra or Launch inherited)
        if (data.hasInheritedPower(ELYTRA) || data.hasInheritedPower(LAUNCH_INTO_AIR)) {
            if (!villager.isOnGround() && villager.age % 2 == 0) {
                spawnAroundBody(world, villager, rand, width, height, ParticleTypes.CLOUD, 0.02);
            } else if (villager.age % 14 == 0) {
                double py = villager.getY() + height * 0.65;
                world.addParticle(ParticleTypes.END_ROD,
                        villager.getX() + (rand.nextDouble() - 0.5) * width,
                        py,
                        villager.getZ() + (rand.nextDouble() - 0.5) * width,
                        0.0, 0.01, 0.0);
            }
        }

        // 8. Shulk: subtle enchanted armor glint (only when Natural Armor inherited)
        if (data.hasInheritedPower(NATURAL_ARMOR) && villager.age % 9 == 0) {
            spawnAroundBody(world, villager, rand, width, height, ParticleTypes.ENCHANT, 0.05);
        }

        // 9. Feline: agile sparkle when jumping or moving fast (only when Sprint Jump or Scare Creepers inherited)
        if ((data.hasInheritedPower(SPRINT_JUMP) || data.hasInheritedPower(SCARE_CREEPERS))
                && (!villager.isOnGround() || villager.getVelocity().horizontalLengthSquared() > 0.02)
                && villager.age % 10 == 0) {
            spawnAroundBody(world, villager, rand, width, height, ParticleTypes.WAX_OFF, 0.02);
        }

        // 10. Arachnid: subtle dark puff when climbing (only when Climbing inherited)
        if (data.hasInheritedPower(CLIMBING) && villager.horizontalCollision && villager.age % 4 == 0) {
            spawnAroundBody(world, villager, rand, width, height, ParticleTypes.CRIT, 0.02);
        }
    }

    private static void spawnAroundBody(
            World world,
            VillagerEntityMCA villager,
            Random rand,
            double width,
            double height,
            ParticleEffect effect,
            double speed
    ) {
        double px = villager.getX() + (rand.nextDouble() - 0.5) * (width * 1.2);
        double py = villager.getY() + 0.15 + rand.nextDouble() * (height * 0.85);
        double pz = villager.getZ() + (rand.nextDouble() - 0.5) * (width * 1.2);
        world.addParticle(effect, px, py, pz,
                (rand.nextDouble() - 0.5) * speed,
                rand.nextDouble() * speed,
                (rand.nextDouble() - 0.5) * speed);
    }
}
