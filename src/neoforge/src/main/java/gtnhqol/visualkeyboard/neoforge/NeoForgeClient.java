package gtnhqol.visualkeyboard.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.visualkeyboard.Keyboard;
import gtnhqol.visualkeyboard.VisualKeyboard;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** The NeoForge entry point: a client-only mod (it does nothing on a dedicated server). */
@Mod(value = VisualKeyboard.MODID, dist = Dist.CLIENT)
public final class NeoForgeClient {

    public NeoForgeClient() {
        VisualKeyboard.combos = new NeoForgeCombos();
        NeoForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonPressed.Pre e) -> {
            if (Keyboard.mousePressed(e.getScreen(), e.getMouseX(), e.getMouseY(), e.getButton())) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonReleased.Pre e) ->
                Keyboard.mouseReleased(e.getScreen(), e.getButton()));
        NeoForge.EVENT_BUS.addListener((ScreenEvent.KeyPressed.Pre e) -> {
            //#if <=1.21.1
            InputConstants.Key key = InputConstants.getKey(e.getKeyCode(), e.getScanCode());
            //#else
            InputConstants.Key key = InputConstants.getKey(e.getKeyEvent());
            //#endif
            if (Keyboard.keyPressed(e.getScreen(), key)) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.KeyReleased.Pre e) -> {
            //#if <=1.21.1
            InputConstants.Key key = InputConstants.getKey(e.getKeyCode(), e.getScanCode());
            //#else
            InputConstants.Key key = InputConstants.getKey(e.getKeyEvent());
            //#endif
            if (Keyboard.keyReleased(e.getScreen(), key)) e.setCanceled(true);
        });
    }
}
