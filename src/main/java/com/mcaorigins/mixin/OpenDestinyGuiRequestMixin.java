package com.mcaorigins.mixin;

import com.mcaorigins.config.McaOriginsConfig;
import net.conczin.mca.network.s2c.OpenDestinyGuiRequest;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forces MCA's Destiny onboarding flow to skip location selection/teleportation
 * so Origins always controls the player's starting dimension & spawn point
 * (e.g., Blazeborn spawning in the Nether), while keeping MCA character customization intact.
 * Compatible with both MCA 7.7.x and MCA 7.8.1+.
 */
@Mixin(OpenDestinyGuiRequest.class)
public abstract class OpenDestinyGuiRequestMixin {
    @Inject(method = "allowTeleportation", at = @At("RETURN"), cancellable = true, remap = false)
    private void mcaOrigins$disableDestinyTeleportation(CallbackInfoReturnable<Boolean> cir) {
        if (McaOriginsConfig.get().disableMcaDestinyTeleportation) {
            cir.setReturnValue(false);
        }
    }
}
