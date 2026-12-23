package gtnhqol.visualkeyboard;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/**
 * An on-screen keyboard on the controls screen, ported from the keyboard in GT New Horizons' fork of Controlling.
 * The shared code is in common/; each loader module hands it the screen's mouse and key events and says how bindings
 * carry Ctrl, Shift and Alt.
 */
public final class VisualKeyboard {

    public static final String MODID = "visualkeyboard";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** Set by the loader module when it starts. */
    public static Combos combos;

    private VisualKeyboard() {
    }
}
