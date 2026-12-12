package com.mcaorigins.ai;

import com.mcaorigins.config.McaOriginsConfig;
import com.mcaorigins.inheritance.OriginInheritanceData;
import com.mcaorigins.inheritance.OriginInheritanceEngine;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerManager;
import io.github.apace100.apoli.power.type.CooldownPowerType;
import io.github.apace100.apoli.power.type.LaunchPowerType;
import io.github.apace100.apoli.power.type.PowerType;
import io.github.apace100.apoli.power.type.TogglePowerType;
import io.github.apace100.origins.entity.EnderianPearlEntity;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.ai.MoveState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Brings inherited Origin powers to life on MCA child villagers (NPCs),
 * giving them Enderman-like teleport intelligence and autonomous ability usage.
 */
public final class NpcOriginPowerController {
    private static final Identifier THROW_ENDER_PEARL_ID = Identifier.of("origins", "throw_ender_pearl");
    private static final Identifier WATER_VULNERABILITY_ID = Identifier.of("origins", "water_vulnerability");
    private static final Identifier LAUNCH_INTO_AIR_ID = Identifier.of("origins", "launch_into_air");
    private static final Identifier ELYTRA_ID = Identifier.of("origins", "elytra");
    private static final Identifier PHANTOMIZE_ID = Identifier.of("origins", "phantomize");
    private static final Identifier LAY_EGGS_ID = Identifier.of("origins", "lay_eggs");
    private static final Identifier BURN_IN_DAYLIGHT_ID = Identifier.of("origins", "burn_in_daylight");
    private static final Identifier CLIMBING_TOGGLE_ID = Identifier.of("origins", "climbing_toggle");
    private static final Identifier WATER_BREATHING_ID = Identifier.of("origins", "water_breathing");

    private static final RegistryKey<DamageType> HURT_BY_WATER_KEY =
            RegistryKey.of(RegistryKeys.DAMAGE_TYPE, Identifier.of("origins", "hurt_by_water"));
    private static final RegistryKey<DamageType> NO_WATER_FOR_GILLS_KEY =
            RegistryKey.of(RegistryKeys.DAMAGE_TYPE, Identifier.of("origins", "no_water_for_gills"));

    private static final Map<UUID, Long> NEXT_ACTIVE_TICK = new WeakHashMap<>();
    private static final Map<UUID, Long> NEXT_AMBIENT_TELEPORT_TICK = new WeakHashMap<>();
    private static final Map<UUID, Boolean> WAS_SLEEPING = new WeakHashMap<>();

    private NpcOriginPowerController() {
    }

    public static void tick(VillagerEntityMCA villager) {
        if (villager.getWorld().isClient || !villager.isAlive()) {
            return;
        }

        OriginInheritanceData data = OriginInheritanceEngine.getVillagerData(villager);
        if (!data.isInitialized() || data.getInheritedPowers().isEmpty()) {
            return;
        }

        McaOriginsConfig config = McaOriginsConfig.get();
        if (!config.enableNpcActivePowers) {
            return;
        }

        // Gentle glide softening every tick if Elytrian child launched into the air
        if (data.hasInheritedPower(ELYTRA_ID) && !villager.isOnGround() && villager.getVelocity().y < -0.35) {
            Vec3d vel = villager.getVelocity();
            villager.setVelocity(vel.x, Math.max(vel.y, -0.35), vel.z);
            villager.fallDistance = 0.0f;
        }

        // Run main AI decisions every 10 ticks (0.5s) to keep overhead negligible
        if ((villager.age + villager.getId()) % 10 != 0) {
            return;
        }

        ServerWorld world = (ServerWorld) villager.getWorld();
        long now = world.getTime();

        // 1. Avian Lay Eggs on waking up
        if (data.hasInheritedPower(LAY_EGGS_ID)) {
            handleLayEggs(villager, world);
        }

        // 2. Arachnid Climbing auto-toggle when pressing against walls
        if (data.hasInheritedPower(Identifier.of("origins", "climbing"))) {
            handleArachnidClimbing(villager);
        }

        // 3. Phantomize toggle AI (danger or spooky nighttime wandering)
        if (data.hasInheritedPower(PHANTOMIZE_ID)) {
            handlePhantomize(villager, world, config);
        }

        // 4. Merling water-seeking when low on air on land
        if (data.hasInheritedPower(WATER_BREATHING_ID)
                && !villager.isSubmergedInWater()
                && villager.getAir() < villager.getMaxAir() / 2) {
            nudgeTowardWater(villager, world);
        }

        // Don't trigger teleport/launch while sleeping or riding
        if (villager.isSleeping() || villager.hasVehicle()) {
            return;
        }

        long nextAllowed = NEXT_ACTIVE_TICK.getOrDefault(villager.getUuid(), 0L);
        if (now < nextAllowed) {
            return;
        }

        // 5. Enderian Teleport AI (Enderman + Enderian Pearl intelligence)
        if (data.hasInheritedPower(THROW_ENDER_PEARL_ID)) {
            if (tryUseEnderianTeleport(villager, world, data, config, now)) {
                long cooldownTicks = Math.max(30L, Math.round(45.0 * config.npcActivePowerCooldownMultiplier));
                NEXT_ACTIVE_TICK.put(villager.getUuid(), now + cooldownTicks);
                return;
            }
        }

        // 6. Elytrian Launch Into Air
        if (data.hasInheritedPower(LAUNCH_INTO_AIR_ID)) {
            if (tryUseLaunchIntoAir(villager, world, config)) {
                long cooldownTicks = Math.max(100L, Math.round(200.0 * config.npcActivePowerCooldownMultiplier));
                NEXT_ACTIVE_TICK.put(villager.getUuid(), now + cooldownTicks);
                return;
            }
        }

        // 7. Shelter nudge for Water Vulnerability or Burn in Daylight
        if ((data.hasInheritedPower(WATER_VULNERABILITY_ID) && villager.isTouchingWaterOrRain())
                || (data.hasInheritedPower(BURN_IN_DAYLIGHT_ID) && world.isDay() && world.isSkyVisible(villager.getBlockPos()))) {
            nudgeTowardShelter(villager, world);
        }
    }

    private static boolean tryUseEnderianTeleport(
            VillagerEntityMCA villager,
            ServerWorld world,
            OriginInheritanceData data,
            McaOriginsConfig config,
            long now
    ) {
        CooldownPowerType cooldownPower = null;
        Power power = PowerManager.getNullable(THROW_ENDER_PEARL_ID);
        PowerHolderComponent holder = PowerHolderComponent.getNullable(villager);
        if (power != null && holder != null) {
            PowerType rawType = holder.getPowerType(power);
            if (rawType instanceof CooldownPowerType cp) {
                if (!cp.canUse()) {
                    return false;
                }
                cooldownPower = cp;
            }
        }

        boolean avoidWater = data.hasInheritedPower(WATER_VULNERABILITY_ID);
        boolean isStaying = villager.getVillagerBrain().getMoveState() == MoveState.STAY;

        // Priority A: Escaping water/rain immediately if water-vulnerable
        if (avoidWater && villager.isTouchingWaterOrRain()) {
            BlockPos drySpot = findNearbyDryShelteredPos(world, villager.getBlockPos(), 16, true);
            if (drySpot != null) {
                return executeEnderianTeleport(villager, world, drySpot, cooldownPower, true);
            }
        }

        // Priority B: Enderman reflex — dodge/escape whenever hurt or threatened by nearby hostile mob
        LivingEntity threat = findNearestThreat(villager, world, 7.5);
        if (villager.hurtTime > 0 || (threat != null && (villager.getHealth() < villager.getMaxHealth() * 0.8f || villager.squaredDistanceTo(threat) < 20.0))) {
            Vec3d away;
            if (threat != null) {
                away = villager.getPos().subtract(threat.getPos());
            } else {
                double angle = world.random.nextDouble() * Math.PI * 2.0;
                away = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
            }
            if (away.horizontalLengthSquared() > 0.01) {
                away = new Vec3d(away.x, 0, away.z).normalize().multiply(9.0);
                BlockPos candidate = BlockPos.ofFloored(villager.getX() + away.x, villager.getY(), villager.getZ() + away.z);
                BlockPos safe = findSafeLandingSpot(world, candidate, 5, avoidWater);
                if (safe != null) {
                    return executeEnderianTeleport(villager, world, safe, cooldownPower, true);
                }
            }
        }

        // Priority C: Catching up to player when following
        if (villager.getVillagerBrain().getMoveState() == MoveState.FOLLOW) {
            PlayerEntity targetPlayer = world.getClosestPlayer(villager, 32.0);
            if (targetPlayer != null && !targetPlayer.isSpectator()) {
                double distSq = villager.squaredDistanceTo(targetPlayer);
                if (distSq > 7.5 * 7.5 && distSq < 28.0 * 28.0) {
                    BlockPos nearPlayer = findSafeLandingSpot(world, targetPlayer.getBlockPos(), 3, avoidWater);
                    if (nearPlayer != null) {
                        return executeEnderianTeleport(villager, world, nearPlayer, cooldownPower, false);
                    }
                }
            }
        }

        // Priority D: Combat blink toward distant target (e.g. guard/defending)
        if (villager.getTarget() != null && villager.getTarget().isAlive()) {
            double distSq = villager.squaredDistanceTo(villager.getTarget());
            if (distSq > 7.0 * 7.0 && distSq < 22.0 * 22.0) {
                BlockPos nearTarget = findSafeLandingSpot(world, villager.getTarget().getBlockPos(), 3, avoidWater);
                if (nearTarget != null) {
                    return executeEnderianTeleport(villager, world, nearTarget, cooldownPower, false);
                }
            }
        }

        // Don't casually wander-teleport if the player told the child to STAY
        if (isStaying || !config.enableIdleOriginBehaviors) {
            return false;
        }

        long nextAmbient = NEXT_AMBIENT_TELEPORT_TICK.getOrDefault(villager.getUuid(), 0L);
        if (now < nextAmbient) {
            return false;
        }

        // Priority E: Teleport shortcut toward current MCA walk target
        BlockPos chosenDestination = null;
        Optional<WalkTarget> walkTarget = villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET);
        if (walkTarget.isPresent()) {
            BlockPos goalPos = walkTarget.get().getLookTarget().getBlockPos();
            double distSq = villager.getBlockPos().getSquaredDistance(goalPos);
            if (distSq >= 5.0 * 5.0 && distSq <= 24.0 * 24.0) {
                chosenDestination = findSafeLandingSpot(world, goalPos, 3, avoidWater);
            }
        }

        // Priority F: Natural Enderman-style ambient teleporting around their area / near parent
        if (chosenDestination == null) {
            BlockPos anchor = villager.getBlockPos();
            PlayerEntity nearbyPlayer = world.getClosestPlayer(villager, 22.0);
            if (nearbyPlayer != null && !nearbyPlayer.isSpectator() && world.random.nextFloat() < 0.5f) {
                anchor = nearbyPlayer.getBlockPos();
            }
            chosenDestination = findAmbientEndermanSpot(world, villager.getBlockPos(), anchor, avoidWater);
        }

        if (chosenDestination != null) {
            // Mix visible Enderian pearl throws (60%) and classic Enderman blinks (40%)!
            boolean preferInstantBlink = world.random.nextFloat() < 0.4f;
            boolean success = executeEnderianTeleport(villager, world, chosenDestination, cooldownPower, preferInstantBlink);
            if (success) {
                long baseTicks = config.ambientTeleportIntervalSeconds * 20L;
                long jitter = Math.round(baseTicks * (0.65 + world.random.nextDouble() * 0.70));
                NEXT_AMBIENT_TELEPORT_TICK.put(villager.getUuid(), now + Math.max(60L, jitter));
                return true;
            }
        }

        NEXT_AMBIENT_TELEPORT_TICK.put(villager.getUuid(), now + 40L);
        return false;
    }

    /**
     * Performs either a real thrown EnderianPearlEntity (outdoors / with headroom)
     * or an instant Enderman-style blink (indoors / low ceiling / emergency escape).
     */
    private static boolean executeEnderianTeleport(
            VillagerEntityMCA villager,
            ServerWorld world,
            BlockPos targetPos,
            @Nullable CooldownPowerType cooldownPower,
            boolean forceInstantBlink
    ) {
        Vec3d dest = Vec3d.ofBottomCenter(targetPos);
        double dist = villager.getPos().distanceTo(dest);
        if (dist < 2.5) {
            return false;
        }

        boolean hasHeadroom = world.getBlockState(villager.getBlockPos().up(2)).getCollisionShape(world, villager.getBlockPos().up(2)).isEmpty()
                && world.getBlockState(villager.getBlockPos().up(3)).getCollisionShape(world, villager.getBlockPos().up(3)).isEmpty();

        if (!forceInstantBlink && hasHeadroom && dist >= 5.0 && dist <= 22.0) {
            EnderianPearlEntity pearl = new EnderianPearlEntity(world, villager);
            pearl.setPosition(villager.getX(), villager.getEyeY() - 0.1, villager.getZ());

            double dx = dest.x - pearl.getX();
            double dy = (dest.y + 0.5) - pearl.getY();
            double dz = dest.z - pearl.getZ();
            double horizDist = Math.sqrt(dx * dx + dz * dz);

            double arcY = dy + horizDist * 0.22;
            float speed = (float) MathHelper.clamp(0.95 + horizDist * 0.045, 1.05, 1.65);

            aimVillagerToward(villager, dest);
            pearl.setVelocity(dx, arcY, dz, speed, 0.7f);

            world.spawnEntity(pearl);
            world.playSound(null, villager.getX(), villager.getY(), villager.getZ(),
                    SoundEvents.ENTITY_ENDER_PEARL_THROW, villager.getSoundCategory(),
                    0.85f, 0.85f + world.random.nextFloat() * 0.3f);
            world.spawnParticles(ParticleTypes.PORTAL,
                    villager.getX(), villager.getY() + villager.getHeight() * 0.5, villager.getZ(),
                    18, 0.35, 0.5, 0.35, 0.2);

            if (cooldownPower != null) {
                cooldownPower.use();
            }
            return true;
        }

        // Classic Enderman instant blink with portal burst & Enderman teleport sound
        double oldX = villager.getX();
        double oldY = villager.getY();
        double oldZ = villager.getZ();

        world.spawnParticles(ParticleTypes.PORTAL,
                oldX, oldY + villager.getHeight() * 0.5, oldZ,
                28, 0.45, 0.65, 0.45, 0.25);
        world.playSound(null, oldX, oldY, oldZ,
                SoundEvents.ENTITY_ENDERMAN_TELEPORT, villager.getSoundCategory(), 0.9f, 1.0f);

        villager.requestTeleport(dest.x, dest.y, dest.z);
        villager.fallDistance = 0.0f;
        villager.getNavigation().stop();

        world.spawnParticles(ParticleTypes.PORTAL,
                dest.x, dest.y + villager.getHeight() * 0.5, dest.z,
                28, 0.45, 0.65, 0.45, 0.25);
        world.playSound(null, dest.x, dest.y, dest.z,
                SoundEvents.ENTITY_ENDERMAN_TELEPORT, villager.getSoundCategory(), 0.9f, 1.0f);

        if (cooldownPower != null) {
            cooldownPower.use();
        }
        return true;
    }

    private static boolean tryUseLaunchIntoAir(VillagerEntityMCA villager, ServerWorld world, McaOriginsConfig config) {
        if (!villager.isOnGround() || !world.isSkyVisible(villager.getBlockPos().up())) {
            return false;
        }
        Power power = PowerManager.getNullable(LAUNCH_INTO_AIR_ID);
        if (power == null) {
            return false;
        }
        PowerHolderComponent holder = PowerHolderComponent.getNullable(villager);
        if (holder == null) {
            return false;
        }
        PowerType rawType = holder.getPowerType(power);
        if (!(rawType instanceof LaunchPowerType launchPower) || !launchPower.canTrigger()) {
            return false;
        }

        boolean inDanger = villager.hurtTime > 0 || findNearestThreat(villager, world, 6.0) != null;
        boolean playfulHop = config.enableIdleOriginBehaviors
                && villager.getVillagerBrain().getMoveState() != MoveState.STAY
                && world.random.nextInt(36) == 0;

        if (inDanger || playfulHop) {
            launchPower.onUse();
            return true;
        }
        return false;
    }

    private static void handlePhantomize(VillagerEntityMCA villager, ServerWorld world, McaOriginsConfig config) {
        Power power = PowerManager.getNullable(PHANTOMIZE_ID);
        if (power == null) {
            return;
        }
        PowerHolderComponent holder = PowerHolderComponent.getNullable(villager);
        if (holder == null) {
            return;
        }
        PowerType rawType = holder.getPowerType(power);
        if (!(rawType instanceof TogglePowerType toggle)) {
            return;
        }

        boolean threatened = villager.hurtTime > 0
                || villager.getHealth() < villager.getMaxHealth() * 0.5f
                || findNearestThreat(villager, world, 6.5) != null;

        boolean spookyNight = config.enableIdleOriginBehaviors && world.isNight() && world.random.nextInt(50) == 0;

        if ((threatened || spookyNight) && !toggle.isActive() && toggle.canTrigger()) {
            toggle.onUse();
        } else if (!threatened && toggle.isActive() && toggle.canTrigger() && world.random.nextInt(12) == 0) {
            toggle.onUse();
        }
    }

    private static void handleArachnidClimbing(VillagerEntityMCA villager) {
        Power togglePower = PowerManager.getNullable(CLIMBING_TOGGLE_ID);
        if (togglePower == null) {
            return;
        }
        PowerHolderComponent holder = PowerHolderComponent.getNullable(villager);
        if (holder == null) {
            return;
        }
        PowerType rawType = holder.getPowerType(togglePower);
        if (rawType instanceof TogglePowerType toggle && !toggle.isActive() && toggle.canTrigger()) {
            toggle.onUse();
        }
    }

    private static void handleLayEggs(VillagerEntityMCA villager, ServerWorld world) {
        boolean sleepingNow = villager.isSleeping();
        boolean wasSleeping = WAS_SLEEPING.getOrDefault(villager.getUuid(), false);
        WAS_SLEEPING.put(villager.getUuid(), sleepingNow);

        if (wasSleeping && !sleepingNow && world.isDay()) {
            villager.dropStack(new ItemStack(Items.EGG));
            world.playSound(null, villager.getBlockPos(), SoundEvents.ENTITY_CHICKEN_EGG,
                    villager.getSoundCategory(), 1.0f, 1.0f);
        }
    }

    private static void nudgeTowardShelter(VillagerEntityMCA villager, ServerWorld world) {
        if (villager.getNavigation().isFollowingPath()) {
            return;
        }
        BlockPos shelter = findNearbyDryShelteredPos(world, villager.getBlockPos(), 10, true);
        if (shelter != null) {
            villager.moveTowards(shelter, 0.85f);
        }
    }

    private static void nudgeTowardWater(VillagerEntityMCA villager, ServerWorld world) {
        if (villager.getNavigation().isFollowingPath()) {
            return;
        }
        BlockPos origin = villager.getBlockPos();
        for (int attempt = 0; attempt < 20; attempt++) {
            int dx = world.random.nextInt(21) - 10;
            int dy = world.random.nextInt(7) - 3;
            int dz = world.random.nextInt(21) - 10;
            BlockPos pos = origin.add(dx, dy, dz);
            if (world.getFluidState(pos).isOf(Fluids.WATER)) {
                villager.moveTowards(pos, 0.9f);
                return;
            }
        }
    }

    private static LivingEntity findNearestThreat(VillagerEntityMCA villager, ServerWorld world, double range) {
        LivingEntity attacker = villager.getAttacker();
        if (attacker != null && attacker.isAlive() && villager.squaredDistanceTo(attacker) <= range * range) {
            return attacker;
        }
        Box box = villager.getBoundingBox().expand(range);
        List<HostileEntity> hostiles = world.getEntitiesByClass(HostileEntity.class, box, LivingEntity::isAlive);
        HostileEntity closest = null;
        double closestSq = Double.MAX_VALUE;
        for (HostileEntity hostile : hostiles) {
            double d = villager.squaredDistanceTo(hostile);
            if (d < closestSq) {
                closestSq = d;
                closest = hostile;
            }
        }
        return closest;
    }

    private static BlockPos findAmbientEndermanSpot(ServerWorld world, BlockPos currentPos, BlockPos anchor, boolean avoidWater) {
        for (int attempt = 0; attempt < 24; attempt++) {
            int dx = world.random.nextInt(25) - 12;
            int dz = world.random.nextInt(25) - 12;
            if (dx * dx + dz * dz < 16) {
                continue;
            }
            int x = anchor.getX() + dx;
            int z = anchor.getZ() + dz;
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - currentPos.getY()) > 6) {
                y = currentPos.getY() + (world.random.nextInt(5) - 2);
            }
            BlockPos candidate = new BlockPos(x, y, z);
            if (isSafeTeleportSpot(world, candidate, avoidWater)) {
                return candidate;
            }
        }
        return null;
    }

    private static BlockPos findNearbyDryShelteredPos(ServerWorld world, BlockPos origin, int radius, boolean requireRoofInRain) {
        for (int attempt = 0; attempt < 24; attempt++) {
            int dx = world.random.nextInt(radius * 2 + 1) - radius;
            int dz = world.random.nextInt(radius * 2 + 1) - radius;
            for (int dy = -2; dy <= 3; dy++) {
                BlockPos pos = origin.add(dx, dy, dz);
                if (isSafeTeleportSpot(world, pos, true)
                        && (!requireRoofInRain || !world.isRaining() || !world.isSkyVisible(pos))) {
                    return pos;
                }
            }
        }
        return null;
    }

    private static BlockPos findSafeLandingSpot(ServerWorld world, BlockPos center, int searchRadius, boolean avoidWater) {
        if (isSafeTeleportSpot(world, center, avoidWater)) {
            return center;
        }
        for (int i = 0; i < 16; i++) {
            int dx = world.random.nextInt(searchRadius * 2 + 1) - searchRadius;
            int dz = world.random.nextInt(searchRadius * 2 + 1) - searchRadius;
            int x = center.getX() + dx;
            int z = center.getZ() + dz;
            for (int dy = -2; dy <= 3; dy++) {
                BlockPos pos = new BlockPos(x, center.getY() + dy, z);
                if (isSafeTeleportSpot(world, pos, avoidWater)) {
                    return pos;
                }
            }
            int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos surface = new BlockPos(x, topY, z);
            if (Math.abs(topY - center.getY()) <= 6 && isSafeTeleportSpot(world, surface, avoidWater)) {
                return surface;
            }
        }
        return null;
    }

    private static boolean isSafeTeleportSpot(ServerWorld world, BlockPos pos, boolean avoidWater) {
        if (!world.isChunkLoaded(pos)) {
            return false;
        }
        if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
            return false;
        }
        if (!world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()) {
            return false;
        }
        if (!world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()) {
            return false;
        }
        if (!world.getBlockState(pos.up(2)).getCollisionShape(world, pos.up(2)).isEmpty()) {
            return false;
        }
        if (!world.getFluidState(pos).isEmpty() || !world.getFluidState(pos.up()).isEmpty()) {
            return false;
        }
        if (world.getFluidState(pos.down()).isOf(Fluids.LAVA) || world.getFluidState(pos.down()).isOf(Fluids.FLOWING_LAVA)) {
            return false;
        }
        if (avoidWater && world.isRaining() && world.isSkyVisible(pos)) {
            return false;
        }
        return true;
    }

    private static void aimVillagerToward(VillagerEntityMCA villager, Vec3d target) {
        Vec3d eye = villager.getEyePos();
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horizDist = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        double arcBoost = Math.min(6.0, horizDist * 0.22);
        float pitch = (float) -(MathHelper.atan2(dy + arcBoost, horizDist) * (180.0 / Math.PI));
        pitch = MathHelper.clamp(pitch, -45.0f, 35.0f);

        villager.setYaw(yaw);
        villager.setHeadYaw(yaw);
        villager.setPitch(pitch);
    }

    public static boolean shouldPreventLethalHazardDamage(VillagerEntityMCA villager, DamageSource source, float amount) {
        if (!McaOriginsConfig.get().protectChildrenFromLethalOriginHazards) {
            return false;
        }
        OriginInheritanceData data = OriginInheritanceEngine.getVillagerData(villager);
        if (!data.isInitialized() || data.isHuman()) {
            return false;
        }

        boolean isOriginHazard = source.isOf(HURT_BY_WATER_KEY)
                || source.isOf(NO_WATER_FOR_GILLS_KEY)
                || (source.isOf(DamageTypes.ON_FIRE) && data.hasInheritedPower(BURN_IN_DAYLIGHT_ID));

        if (!isOriginHazard) {
            return false;
        }

        if (villager.getHealth() - amount < 4.0f) {
            if (source.isOf(NO_WATER_FOR_GILLS_KEY)) {
                villager.setAir(Math.max(villager.getAir(), 40));
            }
            return true;
        }
        return false;
    }
}
