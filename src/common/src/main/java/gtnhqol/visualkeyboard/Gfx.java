package gtnhqol.visualkeyboard;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
//#if >=26.4
import net.minecraft.client.gui.GuiPipeline;
//#elif >=26.1.2
import net.minecraft.client.renderer.RenderPipelines;
//#endif
import net.minecraft.network.chat.Component;
//#if <=1.20.1
import net.minecraft.client.gui.components.AbstractWidget;
//#elif <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif

/** The few drawing calls the mod needs, under one name for every version. Colours are ARGB. */
public final class Gfx {

    //#if <=1.21.1
    final GuiGraphics g;

    public Gfx(GuiGraphics g) {
        this.g = g;
    }
    //#else
    final GuiGraphicsExtractor g;

    public Gfx(GuiGraphicsExtractor g) {
        this.g = g;
    }
    //#endif

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    void fill(int left, int top, int right, int bottom, int color) {
        g.fill(left, top, right, bottom, color);
    }

    void gradient(int left, int top, int right, int bottom, int topColor, int bottomColor) {
        g.fillGradient(left, top, right, bottom, topColor, bottomColor);
    }

    /** Text with the usual shadow. */
    void text(String text, int x, int y, int color) {
        //#if <=1.21.1
        g.drawString(font(), text, x, y, color);
        //#else
        g.text(font(), text, x, y, color);
        //#endif
    }

    /** Text with the usual shadow, keeping its own style. */
    void text(Component text, int x, int y, int color) {
        //#if <=1.21.1
        g.drawString(font(), text, x, y, color);
        //#else
        g.text(font(), text, x, y, color);
        //#endif
    }

    /** Text without a shadow. */
    void flat(Component text, int x, int y, int color) {
        //#if <=1.21.1
        g.drawString(font(), text, x, y, color, false);
        //#else
        g.text(font(), text, x, y, color, false);
        //#endif
    }

    /**
     * GTNH's 11 x 11 check box: the vanilla disabled button texture with a 2 px border, 3 px at the bottom, and the
     * middle repeated (Forge 1.7.10's GuiCheckBox).
     */
    void checkBox(int x, int y) {
        int[] across = {0, 2, 9, 11};
        int[] from = {0, 2, 198};
        int[] down = {0, 2, 8, 11};
        int[] fromDown = {0, 2, 17};
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                buttonPart(x + across[i], y + down[j], from[i], fromDown[j], across[i + 1] - across[i], down[j + 1] - down[j]);
            }
        }
    }

    private void buttonPart(int x, int y, int u, int v, int width, int height) {
        //#if <=1.20.1
        g.blit(AbstractWidget.WIDGETS_LOCATION, x, y, u, 46 + v, width, height);
        //#elif <=1.21.1
        g.blit(ResourceLocation.withDefaultNamespace("textures/gui/sprites/widget/button_disabled.png"), x, y, u, v,
                width, height, 200, 20);
        //#elif <=26.3
        g.blit(RenderPipelines.GUI_TEXTURED,
                Identifier.withDefaultNamespace("textures/gui/sprites/widget/button_disabled.png"), x, y, u, v, width,
                height, 200, 20);
        //#else
        g.blit(GuiPipeline.TEXTURED,
                Identifier.withDefaultNamespace("textures/gui/sprites/widget/button_disabled.png"), x, y, u, v, width,
                height, 200, 20);
        //#endif
    }

    /** Starts a layer above everything the screen drew, tooltips included. */
    void above() {
        //#if <=1.21.1
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        //#else
        g.nextStratum();
        //#endif
    }

    /**
     * Puts what follows over text already drawn; {@link #endAbove} ends it. 1.21.1 and older test depth, and a
     * shadowed text sits a little in front of the rest.
     */
    void raise() {
        //#if <=1.21.1
        g.pose().pushPose();
        g.pose().translate(0, 0, 1);
        //#endif
    }

    void endAbove() {
        //#if <=1.21.1
        g.pose().popPose();
        //#endif
    }
}
