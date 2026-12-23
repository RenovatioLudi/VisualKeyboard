package gtnhqol.visualkeyboard;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
//#if <=26.2
import net.minecraft.client.Minecraft;
//#endif

import java.util.Set;

/**
 * Keys by the name the game saves them under ("key.keyboard.a"), which is the same in every version. The numbers behind
 * the names changed in 26.3.
 */
public final class Keys {

    public static final String ESCAPE = "key.keyboard.escape";

    /** Set only by the test driver, which cannot hold real keys down: the keys it is holding. */
    public static Set<InputConstants.Key> heldForTest;

    private Keys() {
    }

    public static InputConstants.Key of(String name) {
        return InputConstants.getKey(name);
    }

    /** The name of a binding's key. NeoForge 26.4 saves a modifier after it ("key.keyboard.k:CONTROL"). */
    public static String nameOf(KeyMapping mapping) {
        String saved = mapping.saveString();
        int modifier = saved.indexOf(':');
        return modifier < 0 ? saved : saved.substring(0, modifier);
    }

    /** Whether a key on the keyboard is held down right now. */
    public static boolean isDown(InputConstants.Key key) {
        if (heldForTest != null) return heldForTest.contains(key);
        if (key.equals(InputConstants.UNKNOWN) || key.getType() == InputConstants.Type.MOUSE) return false;
        //#if <=1.21.1
        if (key.getType() != InputConstants.Type.KEYSYM) return false;
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key.getValue());
        //#elif <=26.2
        if (key.getType() != InputConstants.Type.KEYSYM) return false;
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key.getValue());
        //#else
        if (key.getType() != InputConstants.Type.KEYBOARD) return false;
        return InputConstants.isKeyDown(key.getValue());
        //#endif
    }
}
