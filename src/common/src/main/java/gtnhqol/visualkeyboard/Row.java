package gtnhqol.visualkeyboard;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;

/**
 * One key row of the list: its binding, its change and reset buttons, and the keyboard button drawn between them.
 * GTNH leaves 4 px after the change button and 2 px before reset (GuiNewKeyBindingList.java:207-231).
 */
public final class Row {

    public static final int BUTTON_WIDTH = 18;
    public static final int BUTTON_HEIGHT = 20;

    public final KeyMapping key;
    public final AbstractWidget change;
    public final AbstractWidget reset;
    final Keyboard keyboard;
    /** The frame the row was last drawn in, so only rows on screen can be clicked. */
    long drawnFrame = -1;

    Row(Keyboard keyboard, KeyMapping key, AbstractWidget change, AbstractWidget reset) {
        this.keyboard = keyboard;
        this.key = key;
        this.change = change;
        this.reset = reset;
    }

    int buttonLeft() {
        return reset.getX() - 2 - BUTTON_WIDTH;
    }

    /** Where the change button goes, so the keyboard button fits between it and reset. */
    public int changeLeft() {
        return buttonLeft() - 4 - change.getWidth();
    }
}
