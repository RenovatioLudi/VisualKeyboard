package gtnhqol.visualkeyboard.fabric.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.visualkeyboard.Combo;
import gtnhqol.visualkeyboard.fabric.ComboKey;
import net.minecraft.client.KeyMapping;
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
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin implements ComboKey {

    @Shadow
    private static Map<String, KeyMapping> ALL;

    @Shadow
    private InputConstants.Key key;

    @Shadow
    private int clickCount;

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

    @Unique
    private static KeyMappingMixin visualkeyboard$of(KeyMapping mapping) {
        return (KeyMappingMixin) (Object) mapping;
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
            KeyMappingMixin sibling = visualkeyboard$of(other);
            if (sibling != this && sibling.key.equals(key) && sibling.visualkeyboard$combo != Combo.NONE
                    && sibling.visualkeyboard$combo.isDown()) {
                return false;
            }
        }
        return true;
    }

    // The game gives a key to one binding only; every binding on it gets it here.
    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void visualkeyboard$click(InputConstants.Key input, CallbackInfo ci) {
        for (KeyMapping mapping : ALL.values()) {
            KeyMappingMixin binding = visualkeyboard$of(mapping);
            if (binding.key.equals(input) && binding.visualkeyboard$takesPress()) binding.clickCount++;
        }
        ci.cancel();
    }

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void visualkeyboard$set(InputConstants.Key input, boolean held, CallbackInfo ci) {
        for (KeyMapping mapping : ALL.values()) {
            KeyMappingMixin binding = visualkeyboard$of(mapping);
            if (binding.key.equals(input)) binding.setDown(held && binding.visualkeyboard$takesPress());
        }
        ci.cancel();
    }

    // Closing a screen re-reads the keyboard, which would press the bindings a held modifier should keep quiet.
    @Inject(method = "setAll", at = @At("TAIL"))
    private static void visualkeyboard$setAll(CallbackInfo ci) {
        for (KeyMapping mapping : ALL.values()) {
            KeyMappingMixin binding = visualkeyboard$of(mapping);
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
        if (visualkeyboard$combo != visualkeyboard$of(other).visualkeyboard$combo) cir.setReturnValue(false);
    }

    @Inject(method = "getTranslatedKeyMessage", at = @At("RETURN"), cancellable = true)
    private void visualkeyboard$message(CallbackInfoReturnable<Component> cir) {
        if (visualkeyboard$combo != Combo.NONE && !key.equals(InputConstants.UNKNOWN)) {
            cir.setReturnValue(Component.literal(visualkeyboard$combo.label + " + ").append(cir.getReturnValue()));
        }
    }
}
