package com.mcaorigins.mixin;

import com.mcaorigins.config.McaOriginsConfig;
import com.mcaorigins.inheritance.OriginInheritanceData;
import com.mcaorigins.inheritance.OriginInheritanceEngine;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.ai.Pregnancy;
import net.conczin.mca.entity.ai.relationship.Gender;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Pregnancy.class)
public abstract class PregnancyMixin {
    @Shadow
    @Final
    private VillagerEntityMCA mother;

    @Inject(
            method = "createChild(Lnet/conczin/mca/entity/ai/relationship/Gender;Lnet/conczin/mca/entity/VillagerEntityMCA;)Lnet/conczin/mca/entity/VillagerEntityMCA;",
            at = @At("RETURN")
    )
    private void mcaOrigins$inheritSecondGenOrigin(
            Gender gender,
            VillagerEntityMCA father,
            CallbackInfoReturnable<VillagerEntityMCA> cir
    ) {
        if (!McaOriginsConfig.get().allowSecondGenInheritance) {
            return;
        }
        VillagerEntityMCA child = cir.getReturnValue();
        if (child == null) {
            return;
        }

        boolean motherHasOrigin = this.mother != null
                && !OriginInheritanceEngine.getVillagerData(this.mother).isHuman();
        boolean fatherHasOrigin = father != null
                && !OriginInheritanceEngine.getVillagerData(father).isHuman();

        if (!motherHasOrigin && !fatherHasOrigin) {
            return;
        }

        OriginInheritanceData rolled = OriginInheritanceEngine.rollForParents(
                this.mother, father, child.getUuid().getLeastSignificantBits());
        OriginInheritanceEngine.applyToVillager(child, rolled);
    }
}
