package gtnhqol.visualkeyboard;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;

/** Added to Screen: the keyboard of a Controlling screen, or null on any other screen. */
public interface KeyboardHolder {

    Keyboard visualkeyboard$keyboard();

    void visualkeyboard$add(Button button);

    void visualkeyboard$addDrawing(Renderable drawing);
}
