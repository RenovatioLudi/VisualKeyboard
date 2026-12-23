package gtnhqol.visualkeyboard.smoketest;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge entry of the test driver ({@link VkSmoke}). */
@Mod(value = "visualkeyboard_smoketest", dist = Dist.CLIENT)
public final class VkSmokeNeoForge {
    public VkSmokeNeoForge() {
        VkSmoke core = new VkSmoke(false);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> core.tick());
    }
}
