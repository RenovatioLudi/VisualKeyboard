package gtnhqol.visualkeyboard.smoketest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Fabric entry of the test driver ({@link VkSmoke}). */
public final class VkSmokeFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        VkSmoke core = new VkSmoke(true);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> core.tick());
    }
}
