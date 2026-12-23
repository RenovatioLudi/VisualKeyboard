package gtnhqol.visualkeyboard.forge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.visualkeyboard.Keyboard;
import gtnhqol.visualkeyboard.VisualKeyboard;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** The Forge 1.20.1 entry point. Client-only: on a dedicated server it does nothing. */
@Mod(VisualKeyboard.MODID)
public final class ForgeEntry {

    public ForgeEntry() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        Client.init();
    }

    /** Kept in its own class so a server never loads the client classes it names. */
    private static final class Client {
        static void init() {
            VisualKeyboard.combos = new ForgeCombos();
            MinecraftForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonPressed.Pre e) -> {
                if (Keyboard.mousePressed(e.getScreen(), e.getMouseX(), e.getMouseY(), e.getButton())) {
                    e.setCanceled(true);
                }
            });
            MinecraftForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonReleased.Pre e) ->
                    Keyboard.mouseReleased(e.getScreen(), e.getButton()));
            MinecraftForge.EVENT_BUS.addListener((ScreenEvent.KeyPressed.Pre e) -> {
                if (Keyboard.keyPressed(e.getScreen(), InputConstants.getKey(e.getKeyCode(), e.getScanCode()))) {
                    e.setCanceled(true);
                }
            });
            MinecraftForge.EVENT_BUS.addListener((ScreenEvent.KeyReleased.Pre e) -> {
                if (Keyboard.keyReleased(e.getScreen(), InputConstants.getKey(e.getKeyCode(), e.getScanCode()))) {
                    e.setCanceled(true);
                }
            });
        }
    }
}
