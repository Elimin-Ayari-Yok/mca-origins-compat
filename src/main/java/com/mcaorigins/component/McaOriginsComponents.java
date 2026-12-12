package com.mcaorigins.component;

import com.mcaorigins.McaOriginsMod;
import io.github.apace100.apoli.component.PowerHolderComponent;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.util.Identifier;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentFactoryRegistry;
import org.ladysnake.cca.api.v3.entity.EntityComponentInitializer;

public class McaOriginsComponents implements EntityComponentInitializer {
    public static final ComponentKey<VillagerOriginComponent> VILLAGER_ORIGIN =
            ComponentRegistry.getOrCreate(
                    Identifier.of(McaOriginsMod.MOD_ID, "villager_origin"),
                    VillagerOriginComponent.class
            );

    @Override
    public void registerEntityComponentFactories(EntityComponentFactoryRegistry registry) {
        registry.beginRegistration(VillagerEntityMCA.class, VILLAGER_ORIGIN)
                .after(PowerHolderComponent.KEY)
                .end(VillagerOriginComponentImpl::new);
    }
}
