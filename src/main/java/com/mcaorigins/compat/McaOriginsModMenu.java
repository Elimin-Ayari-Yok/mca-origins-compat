package com.mcaorigins.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;

public class McaOriginsModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            if (FabricLoader.getInstance().isModLoaded("cloth-config2")
                    || FabricLoader.getInstance().isModLoaded("cloth-config")) {
                return McaOriginsConfigScreen.create(parent);
            }
            return null;
        };
    }
}
