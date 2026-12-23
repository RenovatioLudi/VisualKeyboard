package gtnhqol.visualkeyboard.mixin;

import gtnhqol.visualkeyboard.Gfx;
import gtnhqol.visualkeyboard.KeyRowWidget;
import gtnhqol.visualkeyboard.Keyboard;
import gtnhqol.visualkeyboard.Row;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes room on each key row for the keyboard button and draws it. Controlling's list places its change and reset
 * buttons every frame, so this catches them there.
 */
@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetMixin implements KeyRowWidget {

    @Unique
    private Row visualkeyboard$row;

    @Override
    public Row visualkeyboard$row() {
        return visualkeyboard$row;
    }

    @Override
    public void visualkeyboard$setRow(Row row) {
        visualkeyboard$row = row;
    }

    @ModifyVariable(method = "setX", at = @At("HEAD"), argsOnly = true)
    private int visualkeyboard$makeRoom(int x) {
        Row row = visualkeyboard$row;
        return row != null && row.change == (Object) this ? row.changeLeft() : x;
    }

    //#if <=1.21.1
    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("TAIL"))
    private void visualkeyboard$drawRowButton(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        Row row = visualkeyboard$row;
        if (row != null && row.reset == (Object) this) {
            visualkeyboard$draw(row, new Gfx(graphics), mouseX, mouseY, partialTick);
        }
    }
    //#elif <=26.3
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("TAIL"))
    private void visualkeyboard$drawRowButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        Row row = visualkeyboard$row;
        if (row != null && row.reset == (Object) this) {
            visualkeyboard$draw(row, new Gfx(graphics), mouseX, mouseY, partialTick);
        }
    }
    //#else
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"))
    private void visualkeyboard$drawRowButton(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Row row = visualkeyboard$row;
        if (row != null && row.reset == (Object) this) {
            visualkeyboard$draw(row, new Gfx(graphics), graphics.mouseX(), graphics.mouseY(), 0);
        }
    }
    //#endif

    @Unique
    private static void visualkeyboard$draw(Row row, Gfx gfx, int mouseX, int mouseY, float partialTick) {
        Keyboard keyboard = Keyboard.current();
        if (keyboard != null) keyboard.drawRowButton(gfx, row, mouseX, mouseY, partialTick);
    }
}
