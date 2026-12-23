package gtnhqol.visualkeyboard.fabric;

import gtnhqol.visualkeyboard.Combo;

/** Added to KeyMapping: the binding's Ctrl, Shift or Alt. */
public interface ComboKey {

    Combo visualkeyboard$combo();

    void visualkeyboard$setCombo(Combo combo);
}
