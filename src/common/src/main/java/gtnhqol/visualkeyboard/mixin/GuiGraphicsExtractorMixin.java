package gtnhqol.visualkeyboard.mixin;

import gtnhqol.visualkeyboard.Keyboard;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drops the list's tooltip while the keyboard is open (GuiNewControls.java:263-267). */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {

    @Shadow
    private Runnable deferredTooltip;

    //#if <=26.3
    @Inject(method = "extractDeferredElements(IIF)V", at = @At("HEAD"))
    //#else
    @Inject(method = "extractDeferredElements()V", at = @At("HEAD"))
    //#endif
    private void visualkeyboard$noTooltip(CallbackInfo ci) {
        if (Keyboard.hideTooltips) deferredTooltip = null;
    }
}
