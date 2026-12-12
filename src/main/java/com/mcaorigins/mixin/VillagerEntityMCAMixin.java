package com.mcaorigins.mixin;

import com.mcaorigins.ai.NpcOriginPowerController;
import com.mcaorigins.client.OriginVisualEffects;
import com.mcaorigins.component.VillagerOriginHolder;
import com.mcaorigins.inheritance.OriginInheritanceData;
import com.mcaorigins.inheritance.OriginInheritanceEngine;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VillagerEntityMCA.class)
public abstract class VillagerEntityMCAMixin implements VillagerOriginHolder {
    @Unique
    private static final TrackedData<NbtCompound> MCA_ORIGINS_DATA =
            DataTracker.registerData(VillagerEntityMCA.class, TrackedDataHandlerRegistry.NBT_COMPOUND);

    @Unique
    private OriginInheritanceData mcaOrigins$cachedData = OriginInheritanceData.uninitialized();

    @Unique
    private NbtCompound mcaOrigins$lastSyncedNbt = null;

    @Override
    public OriginInheritanceData mcaOrigins$getOriginData() {
        VillagerEntityMCA self = (VillagerEntityMCA) (Object) this;
        NbtCompound current = self.getDataTracker().get(MCA_ORIGINS_DATA);
        if (current != this.mcaOrigins$lastSyncedNbt) {
            this.mcaOrigins$lastSyncedNbt = current;
            this.mcaOrigins$cachedData = OriginInheritanceData.fromNbt(current);
        }
        return this.mcaOrigins$cachedData;
    }

    @Override
    public void mcaOrigins$setOriginData(OriginInheritanceData data) {
        VillagerEntityMCA self = (VillagerEntityMCA) (Object) this;
        OriginInheritanceData safe = data != null ? data : OriginInheritanceData.uninitialized();
        NbtCompound nbt = safe.toNbt();
        this.mcaOrigins$cachedData = safe;
        this.mcaOrigins$lastSyncedNbt = nbt;
        self.getDataTracker().set(MCA_ORIGINS_DATA, nbt);
    }

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void mcaOrigins$initOriginTracker(DataTracker.Builder builder, CallbackInfo ci) {
        builder.add(MCA_ORIGINS_DATA, new NbtCompound());
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void mcaOrigins$writeCustomOriginData(NbtCompound nbt, CallbackInfo ci) {
        VillagerEntityMCA self = (VillagerEntityMCA) (Object) this;
        OriginInheritanceData data = OriginInheritanceEngine.getVillagerData(self);
        if (data.isInitialized()) {
            OriginInheritanceData.writeIntoParentNbt(nbt, data);
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void mcaOrigins$readCustomOriginData(NbtCompound nbt, CallbackInfo ci) {
        OriginInheritanceData data = OriginInheritanceData.readFromParentNbt(nbt);
        if (data != null && data.isInitialized()) {
            this.mcaOrigins$setOriginData(data);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void mcaOrigins$tickNpcOriginPowers(CallbackInfo ci) {
        VillagerEntityMCA self = (VillagerEntityMCA) (Object) this;
        if (self.getWorld().isClient) {
            OriginVisualEffects.tickClient(self);
        } else {
            if ((self.age + self.getId()) % 40 == 0) {
                OriginInheritanceEngine.ensureSyncedAndHeal(self);
            }
            NpcOriginPowerController.tick(self);
        }
    }

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void mcaOrigins$guardLethalOriginHazards(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        VillagerEntityMCA self = (VillagerEntityMCA) (Object) this;
        if (!self.getWorld().isClient && NpcOriginPowerController.shouldPreventLethalHazardDamage(self, source, amount)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "writeAdditionalConversionData", at = @At("TAIL"))
    private void mcaOrigins$writeConversionOriginData(NbtCompound nbt, CallbackInfo ci) {
        VillagerEntityMCA self = (VillagerEntityMCA) (Object) this;
        OriginInheritanceData data = OriginInheritanceEngine.getVillagerData(self);
        if (data.isInitialized()) {
            OriginInheritanceData.writeIntoParentNbt(nbt, data);
        }
    }

    @Inject(method = "readAdditionalConversionData", at = @At("TAIL"))
    private void mcaOrigins$readConversionOriginData(NbtCompound nbt, CallbackInfo ci) {
        VillagerEntityMCA self = (VillagerEntityMCA) (Object) this;
        OriginInheritanceData data = OriginInheritanceData.readFromParentNbt(nbt);
        if (data != null && data.isInitialized()) {
            OriginInheritanceEngine.applyToVillager(self, data);
        }
    }
}
