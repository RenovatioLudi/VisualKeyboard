package gtnhqol.visualkeyboard.fabric.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.visualkeyboard.Combo;
import gtnhqol.visualkeyboard.fabric.ComboKey;
import net.minecraft.client.KeyMapping;
//#if >1.21.1
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Ctrl, Shift and Alt combos as GTNH's Controlling adds them to 1.7.10 (mixins/early/MixinKeyBinding.java).
 */
// Keep the mixin's own type out of method signatures: Fabric Loader before 0.19 crashes on it.
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin implements ComboKey {

    @Shadow
    private static Map<String, KeyMapping> ALL;

    @Shadow
    private InputConstants.Key key;

    @Shadow
    private int clickCount;

    @Shadow
    private boolean isDown;

    @Shadow
    public abstract void setDown(boolean down);

    @Unique
    private Combo visualkeyboard$combo = Combo.NONE;

    @Override
    public Combo visualkeyboard$combo() {
        return visualkeyboard$combo;
    }

    @Override
    public void visualkeyboard$setCombo(Combo combo) {
        visualkeyboard$combo = combo;
    }

    /**
     * Whether a press of this binding's key is meant for it. A binding with a modifier needs it held; one without stays
     * quiet while another on the same key has its modifier held, unless the key is a modifier itself.
     */
    @Unique
    private boolean visualkeyboard$takesPress() {
        if (visualkeyboard$combo != Combo.NONE) return visualkeyboard$combo.isDown();
        if (Combo.of(key.getName()) != Combo.NONE) return true;
        for (KeyMapping other : ALL.values()) {
            KeyMappingMixin sibling = (KeyMappingMixin) (Object) other;
            if (sibling != this && sibling.key.equals(key) && sibling.visualkeyboard$combo != Combo.NONE
                    && sibling.visualkeyboard$combo.isDown()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether the game would get a press of this key wrong: a binding on it has a modifier, or, up to 1.21.1, it has more
     * than one binding and the game tells only one of them. Every other press is left to the game, along with whatever
     * other mods add to its handling.
     */
    @Unique
    private static boolean visualkeyboard$needed(InputConstants.Key input) {
        int bindings = 0;
        for (KeyMapping mapping : ALL.values()) {
            KeyMappingMixin binding = (KeyMappingMixin) (Object) mapping;
            if (!binding.key.equals(input)) continue;
            if (binding.visualkeyboard$combo != Combo.NONE) return true;
            bindings++;
        }
        //#if <=1.21.1
        return bindings > 1;
        //#else
        return false;
        //#endif
    }

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void visualkeyboard$click(InputConstants.Key input, CallbackInfo ci) {
        if (!visualkeyboard$needed(input)) return;
        for (KeyMapping mapping : ALL.values()) {
            KeyMappingMixin binding = (KeyMappingMixin) (Object) mapping;
            if (binding.key.equals(input) && binding.visualkeyboard$takesPress()) binding.clickCount++;
        }
        ci.cancel();
    }

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void visualkeyboard$set(InputConstants.Key input, boolean held, CallbackInfo ci) {
        if (!visualkeyboard$needed(input)) return;
        for (KeyMapping mapping : ALL.values()) {
            KeyMappingMixin binding = (KeyMappingMixin) (Object) mapping;
            if (binding.key.equals(input)) binding.setDown(held && binding.visualkeyboard$takesPress());
        }
        ci.cancel();
    }

    // Closing a screen re-reads the keyboard, which would press the bindings a held modifier should keep quiet.
    @Inject(method = "setAll", at = @At("TAIL"))
    private static void visualkeyboard$setAll(CallbackInfo ci) {
        for (KeyMapping mapping : ALL.values()) {
            KeyMappingMixin binding = (KeyMappingMixin) (Object) mapping;
            if (mapping.isDown() && !binding.visualkeyboard$takesPress()) binding.setDown(false);
        }
    }

    @Inject(method = "isDown", at = @At("HEAD"), cancellable = true)
    private void visualkeyboard$isDown(CallbackInfoReturnable<Boolean> cir) {
        if (visualkeyboard$combo != Combo.NONE && !visualkeyboard$combo.isDown()) cir.setReturnValue(false);
    }

    @Inject(method = "consumeClick", at = @At("HEAD"), cancellable = true)
    private void visualkeyboard$consumeClick(CallbackInfoReturnable<Boolean> cir) {
        if (visualkeyboard$combo != Combo.NONE && !visualkeyboard$combo.isDown()) {
            clickCount = 0;
            cir.setReturnValue(false);
        }
    }

    // Screens ask a binding whether an event is its key (closing the inventory, dropping from a slot). GTNH 2.2.7 hides
    // the key from such checks while the modifiers held are not the binding's (MixinKeyBinding.java, getKeyCode).
    //#if <=1.21.1
    @Inject(method = "matches(II)Z", at = @At("RETURN"), cancellable = true)
    private void visualkeyboard$matches(int keysym, int scancode, CallbackInfoReturnable<Boolean> cir) {
        visualkeyboard$quiet(cir);
    }

    @Inject(method = "matchesMouse(I)Z", at = @At("RETURN"), cancellable = true)
    private void visualkeyboard$matchesMouse(int button, CallbackInfoReturnable<Boolean> cir) {
        visualkeyboard$quiet(cir);
    }
    //#else
    @Inject(method = "matches(Lnet/minecraft/client/input/KeyEvent;)Z", at = @At("RETURN"), cancellable = true)
    private void visualkeyboard$matches(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        visualkeyboard$quiet(cir);
    }

    @Inject(method = "matchesMouse(Lnet/minecraft/client/input/MouseButtonEvent;)Z", at = @At("RETURN"),
            cancellable = true)
    private void visualkeyboard$matchesMouse(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        visualkeyboard$quiet(cir);
    }
    //#endif

    // 26.2 added a third check, which full screen, screenshot and the like go through.
    //#if >=26.2
    @Inject(method = "matches(Lcom/mojang/blaze3d/platform/InputConstants$Key;)Z", at = @At("RETURN"),
            cancellable = true)
    private void visualkeyboard$matchesKey(InputConstants.Key input, CallbackInfoReturnable<Boolean> cir) {
        visualkeyboard$quiet(cir);
    }
    //#endif

    /** A binding already down still answers, so that its release is seen. */
    @Unique
    private void visualkeyboard$quiet(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !isDown && !visualkeyboard$takesPress()) cir.setReturnValue(false);
    }

    // A new key starts without a modifier, so Reset and Reset All put both back.
    @Inject(method = "setKey", at = @At("HEAD"))
    private void visualkeyboard$setKey(InputConstants.Key newKey, CallbackInfo ci) {
        visualkeyboard$combo = Combo.NONE;
    }

    @Inject(method = "isDefault", at = @At("RETURN"), cancellable = true)
    private void visualkeyboard$isDefault(CallbackInfoReturnable<Boolean> cir) {
        if (visualkeyboard$combo != Combo.NONE) cir.setReturnValue(false);
    }

    @Inject(method = "same", at = @At("RETURN"), cancellable = true)
    private void visualkeyboard$same(KeyMapping other, CallbackInfoReturnable<Boolean> cir) {
        if (visualkeyboard$combo != ((KeyMappingMixin) (Object) other).visualkeyboard$combo) cir.setReturnValue(false);
    }

    @Inject(method = "getTranslatedKeyMessage", at = @At("RETURN"), cancellable = true)
    private void visualkeyboard$message(CallbackInfoReturnable<Component> cir) {
        if (visualkeyboard$combo != Combo.NONE && !key.equals(InputConstants.UNKNOWN)) {
            cir.setReturnValue(Component.literal(visualkeyboard$combo.label + " + ").append(cir.getReturnValue()));
        }
    }
}
