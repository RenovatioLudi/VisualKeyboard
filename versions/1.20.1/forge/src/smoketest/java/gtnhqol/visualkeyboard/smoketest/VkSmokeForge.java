package gtnhqol.visualkeyboard.smoketest;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry of the test driver ({@link VkSmoke}). */
@Mod("visualkeyboard_smoketest")
public final class VkSmokeForge {
    public VkSmokeForge() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        VkSmoke core = new VkSmoke(false);
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) core.tick();
        });
    }
}
