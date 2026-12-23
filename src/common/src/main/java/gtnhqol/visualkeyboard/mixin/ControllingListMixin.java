package gtnhqol.visualkeyboard.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Controlling's lists report a fixed bottom edge, so it has to move up here to leave room for the Key Map button.
 * Skipped without Controlling.
 */
@Pseudo
@Mixin(targets = {"com.blamejared.controlling.client.NewKeyBindsList", "com.blamejared.controlling.client.FreeKeysList"},
        remap = false)
public abstract class ControllingListMixin {

    // method_55443 is getBottom in the Fabric 1.21.1 jar.
    @Inject(method = {"getBottom()I", "method_55443()I"}, at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void visualkeyboard$shorten(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(cir.getReturnValue() - 24);
    }
}
