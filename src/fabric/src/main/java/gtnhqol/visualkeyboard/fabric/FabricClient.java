package gtnhqol.visualkeyboard.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.visualkeyboard.Keyboard;
import gtnhqol.visualkeyboard.VisualKeyboard;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
//#if <=1.20.1
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//#else
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//#endif

/** The Fabric entry point (fabric.mod.json, "client"). */
public final class FabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        VisualKeyboard.combos = new FabricCombos();
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof KeyBindsScreen)) return;
            //#if <=1.21.1
            ScreenMouseEvents.allowMouseClick(screen).register((s, x, y, button) ->
                    !Keyboard.mousePressed(s, x, y, button));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, x, y, button) -> {
                Keyboard.mouseReleased(s, button);
                return true;
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) ->
                    !Keyboard.keyPressed(s, InputConstants.getKey(key, scancode)));
            ScreenKeyboardEvents.allowKeyRelease(screen).register((s, key, scancode, modifiers) ->
                    !Keyboard.keyReleased(s, InputConstants.getKey(key, scancode)));
            //#else
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) ->
                    !Keyboard.mousePressed(s, event.x(), event.y(), event.button()));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
                Keyboard.mouseReleased(s, event.button());
                return true;
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) ->
                    !Keyboard.keyPressed(s, InputConstants.getKey(event)));
            ScreenKeyboardEvents.allowKeyRelease(screen).register((s, event) ->
                    !Keyboard.keyReleased(s, InputConstants.getKey(event)));
            //#endif
        });
    }
}
