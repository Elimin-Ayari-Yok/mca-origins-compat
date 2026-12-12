package com.mcaorigins.mixin.client;

import com.mcaorigins.config.McaOriginsConfig;
import io.github.apace100.origins.component.OriginComponent;
import io.github.apace100.origins.registry.ModComponents;
import net.conczin.mca.DestinyManager;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Delays opening MCA's Destiny character customization screen until the player
 * finishes choosing their Origin so screens never overlap and Origins executes
 * its spawn logic first.
 */
@Mixin(DestinyManager.class)
public abstract class DestinyManagerMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void mcaOrigins$waitForOriginSelection(MinecraftClient client, CallbackInfo ci) {
        if (!McaOriginsConfig.get().disableMcaDestinyTeleportation) {
            return;
        }
        if (client.player == null) {
            return;
        }
        OriginComponent component = ModComponents.ORIGIN.getNullable(client.player);
        if (component != null && (!component.hasAllOrigins() || component.isSelectingOrigin())) {
            ci.cancel();
        }
    }
}
