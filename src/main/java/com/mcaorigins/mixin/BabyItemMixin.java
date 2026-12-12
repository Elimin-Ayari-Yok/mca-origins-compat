package com.mcaorigins.mixin;

import com.mcaorigins.client.OriginTooltipHelper;
import com.mcaorigins.config.McaOriginsConfig;
import com.mcaorigins.inheritance.OriginInheritanceData;
import com.mcaorigins.inheritance.OriginInheritanceEngine;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.item.BabyItem;
import net.conczin.mca.item.components.BabyParentsComponent;
import net.conczin.mca.registry.DataComponentsMCA;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Mixin(BabyItem.class)
public abstract class BabyItemMixin {

    @Inject(method = "createItem", at = @At("RETURN"))
    private static void mcaOrigins$rollOriginOnCreate(
            Entity mother,
            Entity father,
            long seed,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        ItemStack stack = cir.getReturnValue();
        if (stack == null || stack.isEmpty()) {
            return;
        }

        OriginInheritanceData rolled = OriginInheritanceEngine.rollForParents(mother, father, seed);
        NbtComponent existing = stack.getOrDefault(DataComponentsMCA.BABY_NBT, NbtComponent.DEFAULT);
        NbtCompound nbt = existing.copyNbt();
        OriginInheritanceData.writeIntoParentNbt(nbt, rolled);
        stack.set(DataComponentsMCA.BABY_NBT, NbtComponent.of(nbt));
    }

    // MCA 7.7.x: VillagerEntityMCA birthChild(ItemStack, ServerWorld, ServerPlayerEntity)
    @Inject(
            method = "birthChild(Lnet/minecraft/class_1799;Lnet/minecraft/class_3218;Lnet/minecraft/class_3222;)Lnet/conczin/mca/entity/VillagerEntityMCA;",
            at = @At("RETURN"),
            remap = false,
            require = 0
    )
    private void mcaOrigins$applyOriginOnBirthLegacy(
            ItemStack stack,
            ServerWorld world,
            ServerPlayerEntity player,
            CallbackInfoReturnable<VillagerEntityMCA> cir
    ) {
        mcaOrigins$handleBirthResult(stack, world, player, cir.getReturnValue());
    }

    // MCA 7.8.1+: Optional<VillagerEntityMCA> birthChild(ItemStack, ServerWorld, PlayerEntity, Vec3d, BlockPos)
    @Inject(
            method = "birthChild(Lnet/minecraft/class_1799;Lnet/minecraft/class_3218;Lnet/minecraft/class_1657;Lnet/minecraft/class_243;Lnet/minecraft/class_2338;)Ljava/util/Optional;",
            at = @At("RETURN"),
            remap = false,
            require = 0
    )
    private void mcaOrigins$applyOriginOnBirthModern(
            ItemStack stack,
            ServerWorld world,
            PlayerEntity player,
            Vec3d spawnPos,
            BlockPos blockPos,
            CallbackInfoReturnable<Optional<VillagerEntityMCA>> cir
    ) {
        Optional<VillagerEntityMCA> result = cir.getReturnValue();
        if (result == null || result.isEmpty()) {
            return;
        }
        ServerPlayerEntity serverPlayer = player instanceof ServerPlayerEntity sp ? sp : null;
        mcaOrigins$handleBirthResult(stack, world, serverPlayer, result.get());
    }

    @Unique
    private void mcaOrigins$handleBirthResult(
            ItemStack stack,
            ServerWorld world,
            ServerPlayerEntity player,
            VillagerEntityMCA child
    ) {
        if (child == null) {
            return;
        }

        NbtCompound babyNbt = stack.getOrDefault(DataComponentsMCA.BABY_NBT, NbtComponent.DEFAULT).copyNbt();
        OriginInheritanceData data = OriginInheritanceData.readFromParentNbt(babyNbt);

        BabyParentsComponent parents = stack.get(DataComponentsMCA.BABY_PARENTS);

        // Fallback for babies created before installing MCA Origins Compat
        if (data == null && parents != null) {
            Entity mother = mcaOrigins$findEntityByUuid(world, parents.mother());
            Entity father = mcaOrigins$findEntityByUuid(world, parents.father());
            data = OriginInheritanceEngine.rollForParents(mother, father, child.getUuid().getLeastSignificantBits());
        }

        if (data == null) {
            return;
        }

        OriginInheritanceEngine.applyToVillager(child, data);

        // Notify parent players (and placing player if not already notified)
        Set<UUID> notified = new HashSet<>();
        if (parents != null) {
            mcaOrigins$tryAnnounce(world, parents.mother(), child, data, notified);
            mcaOrigins$tryAnnounce(world, parents.father(), child, data, notified);
        }
        if (player != null && notified.add(player.getUuid())) {
            OriginInheritanceEngine.announceBirthToPlayer(player, child, data);
        }
    }

    @Inject(method = "appendTooltip", at = @At("TAIL"))
    private void mcaOrigins$appendOriginTooltip(
            ItemStack stack,
            Item.TooltipContext context,
            List<Text> tooltip,
            TooltipType type,
            CallbackInfo ci
    ) {
        if (!McaOriginsConfig.get().showOriginOnBabyTooltip) {
            return;
        }
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            return;
        }
        NbtComponent babyNbtComponent = stack.get(DataComponentsMCA.BABY_NBT);
        if (babyNbtComponent == null) {
            return;
        }
        OriginInheritanceData data = OriginInheritanceData.readFromParentNbt(babyNbtComponent.copyNbt());
        if (data != null && data.isInitialized()) {
            OriginTooltipHelper.appendOriginTooltip(data, tooltip, false);
        }
    }

    @Unique
    private static Entity mcaOrigins$findEntityByUuid(ServerWorld world, UUID uuid) {
        if (uuid == null) {
            return null;
        }
        Entity entity = world.getEntity(uuid);
        if (entity != null) {
            return entity;
        }
        MinecraftServer server = world.getServer();
        if (server != null) {
            return server.getPlayerManager().getPlayer(uuid);
        }
        return null;
    }

    @Unique
    private static void mcaOrigins$tryAnnounce(
            ServerWorld world,
            UUID uuid,
            VillagerEntityMCA child,
            OriginInheritanceData data,
            Set<UUID> notified
    ) {
        if (uuid == null || !notified.add(uuid)) {
            return;
        }
        MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        ServerPlayerEntity parentPlayer = server.getPlayerManager().getPlayer(uuid);
        if (parentPlayer != null) {
            OriginInheritanceEngine.announceBirthToPlayer(parentPlayer, child, data);
        }
    }
}
