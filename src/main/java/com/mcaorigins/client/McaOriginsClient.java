package com.mcaorigins.client;

import net.fabricmc.api.ClientModInitializer;

public class McaOriginsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Client hooks are registered via mixins (BabyItem tooltip & InteractScreen overlay)
        // and Mod Menu / Cloth Config integration.
    }
}
