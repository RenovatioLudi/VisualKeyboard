package gtnhqol.visualkeyboard.mixin;

import gtnhqol.visualkeyboard.ControlsScreens;
import gtnhqol.visualkeyboard.Gfx;
import gtnhqol.visualkeyboard.Keyboard;
import gtnhqol.visualkeyboard.KeyboardHolder;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
//#if <=1.20.1
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//#else
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//#endif
//#if <=1.21.1
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.util.FormattedCharSequence;
//#endif
import java.util.List;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//#if <=26.3
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//#endif
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the keyboard over Controlling's screen, and keeps what it covers from reacting to the mouse. */
@Mixin(Screen.class)
public abstract class ScreenMixin implements KeyboardHolder {

    //#if <=1.21.1
    @Unique
    private static final String VISUALKEYBOARD$RENDER = "renderWithTooltip";
    //#else
    @Unique
    private static final String VISUALKEYBOARD$RENDER = "extractRenderStateWithTooltipAndSubtitles";
    //#endif

    @Unique
    private Keyboard visualkeyboard$keyboard;
    //#if <=26.3
    @Unique
    private int visualkeyboard$mouseX;
    //#endif

    // addRenderableWidget is generic, and the Forge 1.20.1 build cannot rename a shadow of it: add() does what it does.
    //#if <=1.20.1
    @Shadow
    @Final
    private List<NarratableEntry> narratables;
    //#else
    @Shadow
    protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);
    //#endif

    // 26.4 has no addRenderableOnly, so the list it added to is used on every version.
    @Shadow
    @Final
    private List<Renderable> renderables;

    @Override
    public Keyboard visualkeyboard$keyboard() {
        if (visualkeyboard$keyboard == null && (Object) this instanceof KeyBindsScreen screen
                && ControlsScreens.isControlling(screen)) {
            visualkeyboard$keyboard = new Keyboard(screen);
        }
        return visualkeyboard$keyboard;
    }

    @Override
    public void visualkeyboard$add(Button button) {
        //#if <=1.20.1
        renderables.add(button);
        @SuppressWarnings("unchecked")
        List<GuiEventListener> children = (List<GuiEventListener>) ((Screen) (Object) this).children();
        children.add(button);
        narratables.add(button);
        //#else
        addRenderableWidget(button);
        //#endif
    }

    @Override
    public void visualkeyboard$addDrawing(Renderable drawing) {
        renderables.add(drawing);
    }

    //#if <=1.21.1
    @Inject(method = VISUALKEYBOARD$RENDER, at = @At("HEAD"))
    private void visualkeyboard$before(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Keyboard keyboard = visualkeyboard$keyboard();
        if (keyboard != null) keyboard.beforeRender();
    }

    // Only the x moves: at -1 nothing on the screen is under the mouse.
    @ModifyVariable(method = VISUALKEYBOARD$RENDER, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int visualkeyboard$hide(int value, GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        visualkeyboard$mouseX = mouseX;
        Keyboard keyboard = visualkeyboard$keyboard();
        return keyboard != null && keyboard.covers(mouseX, mouseY) ? -1 : value;
    }

    @Inject(method = VISUALKEYBOARD$RENDER, at = @At("TAIL"))
    private void visualkeyboard$after(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Keyboard keyboard = visualkeyboard$keyboard();
        if (keyboard != null) keyboard.afterRender(new Gfx(graphics), visualkeyboard$mouseX, mouseY);
    }

    @Inject(method = "setTooltipForNextRenderPass(Ljava/util/List;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void visualkeyboard$noTooltip(List<FormattedCharSequence> lines, ClientTooltipPositioner positioner,
            boolean override, CallbackInfo ci) {
        if (Keyboard.hideTooltips) ci.cancel();
    }
    //#elif <=26.3
    @Inject(method = VISUALKEYBOARD$RENDER, at = @At("HEAD"))
    private void visualkeyboard$before(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        Keyboard keyboard = visualkeyboard$keyboard();
        if (keyboard != null) keyboard.beforeRender();
    }

    // Only the x moves: at -1 nothing on the screen is under the mouse.
    @ModifyVariable(method = VISUALKEYBOARD$RENDER, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int visualkeyboard$hide(int value, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        visualkeyboard$mouseX = mouseX;
        Keyboard keyboard = visualkeyboard$keyboard();
        return keyboard != null && keyboard.covers(mouseX, mouseY) ? -1 : value;
    }

    @Inject(method = VISUALKEYBOARD$RENDER, at = @At("TAIL"))
    private void visualkeyboard$after(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        Keyboard keyboard = visualkeyboard$keyboard();
        if (keyboard != null) keyboard.afterRender(new Gfx(graphics), visualkeyboard$mouseX, mouseY);
    }
    //#else
    @Inject(method = VISUALKEYBOARD$RENDER, at = @At("HEAD"))
    private void visualkeyboard$before(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Keyboard keyboard = visualkeyboard$keyboard();
        if (keyboard == null) return;
        keyboard.beforeRender();
        if (keyboard.covers(graphics.mouseX(), graphics.mouseY())) {
            ((GuiGraphicsExtractorAccessor) graphics).visualkeyboard$setMouseSuppressed(true);
        }
    }

    @Inject(method = VISUALKEYBOARD$RENDER, at = @At("TAIL"))
    private void visualkeyboard$after(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Keyboard keyboard = visualkeyboard$keyboard();
        if (keyboard == null) return;
        ((GuiGraphicsExtractorAccessor) graphics).visualkeyboard$setMouseSuppressed(false);
        keyboard.afterRender(new Gfx(graphics), graphics.mouseX(), graphics.mouseY());
    }
    //#endif
}
