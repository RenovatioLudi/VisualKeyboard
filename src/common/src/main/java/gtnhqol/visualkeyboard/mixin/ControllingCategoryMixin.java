package gtnhqol.visualkeyboard.mixin;

import gtnhqol.visualkeyboard.Gfx;
import gtnhqol.visualkeyboard.Search;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the search highlight over a category heading of Controlling's list, once the heading is drawn. */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsList$CategoryEntry", remap = false)
public abstract class ControllingCategoryMixin {

    //#if <=1.21.1
    // m_6311_ and method_25343 are render in the Forge 1.20.1 and Fabric jars.
    @Inject(method = {"render", "m_6311_", "method_25343"}, at = @At("TAIL"), remap = false)
    private void visualkeyboard$highlight(GuiGraphics graphics, int index, int top, int left, int width, int height,
            int mouseX, int mouseY, boolean hovered, float partialTick, CallbackInfo ci) {
        Search.markHeading(new Gfx(graphics), this, top, height);
    }
    //#elif <=26.3
    @Inject(method = "extractContent", at = @At("TAIL"), remap = false)
    private void visualkeyboard$highlight(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
            float partialTick, CallbackInfo ci) {
        Search.markHeading(new Gfx(graphics), this);
    }
    //#else
    @Inject(method = "extractContent", at = @At("TAIL"), remap = false)
    private void visualkeyboard$highlight(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
        Search.markHeading(new Gfx(graphics), this);
    }
    //#endif
}
