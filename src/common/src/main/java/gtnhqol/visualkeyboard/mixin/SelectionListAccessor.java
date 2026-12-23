package gtnhqol.visualkeyboard.mixin;

import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.20.1 only: the list keeps its top and bottom edges in fields. */
@Mixin(AbstractSelectionList.class)
public interface SelectionListAccessor {

    @Accessor("y0")
    int visualkeyboard$y0();

    @Accessor("y1")
    int visualkeyboard$y1();

    @Accessor("y1")
    void visualkeyboard$setY1(int bottom);
}
