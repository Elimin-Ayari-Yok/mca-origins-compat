package com.mcaorigins;

import com.mcaorigins.command.McaOriginsCommand;
import com.mcaorigins.config.McaOriginsConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class McaOriginsMod implements ModInitializer {
    public static final String MOD_ID = "mca_origins";
    public static final Logger LOGGER = LoggerFactory.getLogger("MCA Origins Compat");
    public static final Identifier POWER_SOURCE_ID = Identifier.of(MOD_ID, "inherited_origin");

    @Override
    public void onInitialize() {
        McaOriginsConfig.load();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                McaOriginsCommand.register(dispatcher));
        LOGGER.info("MCA Origins Compat initialized (originChance={}%, powerChance={}%)",
                McaOriginsConfig.get().originInheritanceChance,
                McaOriginsConfig.get().powerInheritanceChance);
    }
}
