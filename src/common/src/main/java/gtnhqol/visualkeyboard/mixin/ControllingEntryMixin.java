package gtnhqol.visualkeyboard.mixin;

import gtnhqol.visualkeyboard.ControlsScreens;
import gtnhqol.visualkeyboard.Gfx;
import gtnhqol.visualkeyboard.Search;
import net.minecraft.client.gui.Font;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
//#endif
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shortens a long binding name in a key row of Controlling's list, and draws the search highlight over the row. */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsList$KeyEntry", remap = false)
public abstract class ControllingEntryMixin {

    //#if <=1.21.1
    // m_6311_ and method_25343 are render in the Forge 1.20.1 and Fabric jars.
    @ModifyArg(method = {"render", "m_6311_", "method_25343"}, index = 1, remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I",
            remap = true))
    private Component visualkeyboard$name(Font font, Component name, int x, int y, int color) {
        return Search.name(this, name, x, y);
    }

    @Inject(method = {"render", "m_6311_", "method_25343"}, at = @At("HEAD"), remap = false)
    private void visualkeyboard$beforeRow(GuiGraphics graphics, int index, int top, int left, int width, int height,
            int mouseX, int mouseY, boolean hovered, float partialTick, CallbackInfo ci) {
        Search.beforeRow(this);
    }

    @Inject(method = {"render", "m_6311_", "method_25343"}, at = @At("TAIL"), remap = false)
    private void visualkeyboard$highlight(GuiGraphics graphics, int index, int top, int left, int width, int height,
            int mouseX, int mouseY, boolean hovered, float partialTick, CallbackInfo ci) {
        Search.markRow(new Gfx(graphics), this, ControlsScreens.nameLeft(this, left), top + height / 2 - 4);
    }
    //#elif <=26.3
    @Inject(method = "extractContent", at = @At("HEAD"), remap = false)
    private void visualkeyboard$beforeRow(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
            float partialTick, CallbackInfo ci) {
        Search.beforeRow(this);
    }

    @Inject(method = "extractContent", at = @At("TAIL"), remap = false)
    private void visualkeyboard$highlight(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
            float partialTick, CallbackInfo ci) {
        KeyBindsList.Entry entry = (KeyBindsList.Entry) (Object) this;
        Search.markRow(new Gfx(graphics), this, entry.getContentX(), entry.getContentYMiddle() - 4);
    }
    //#else
    @Inject(method = "extractContent", at = @At("HEAD"), remap = false)
    private void visualkeyboard$beforeRow(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
        Search.beforeRow(this);
    }

    @Inject(method = "extractContent", at = @At("TAIL"), remap = false)
    private void visualkeyboard$highlight(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
        KeyBindsList.Entry entry = (KeyBindsList.Entry) (Object) this;
        Search.markRow(new Gfx(graphics), this, entry.getContentX(), entry.getContentYMiddle() - 4);
    }
    //#endif

    //#if >=26.1.2
    @ModifyArg(method = "extractContent", index = 1, remap = false, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V",
            remap = true))
    private Component visualkeyboard$name(Font font, Component name, int x, int y, int color) {
        return Search.name(this, name, x, y);
    }
    //#endif
}
