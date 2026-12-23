package gtnhqol.visualkeyboard.fabric.mixin;

import gtnhqol.visualkeyboard.fabric.ComboFile;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Saves the modifiers with the options and reads them back (GTNH's MixinGameSettings.java:33-77). */
@Mixin(Options.class)
public abstract class OptionsMixin {

    @Inject(method = "load", at = @At("TAIL"))
    private void visualkeyboard$load(CallbackInfo ci) {
        ComboFile.load((Options) (Object) this);
    }

    @Inject(method = "save", at = @At("TAIL"))
    private void visualkeyboard$save(CallbackInfo ci) {
        ComboFile.save((Options) (Object) this);
    }
}
