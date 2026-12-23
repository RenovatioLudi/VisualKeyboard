package gtnhqol.visualkeyboard.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 26.4 draws widgets with the mouse position it holds, so covering the screen means suppressing it there. */
@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsExtractorAccessor {

    @Accessor("mouseSuppressed")
    void visualkeyboard$setMouseSuppressed(boolean suppressed);
}
