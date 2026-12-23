package gtnhqol.visualkeyboard;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/** How this loader stores a binding's modifier. NeoForge and Forge have their own; the Fabric build adds one. */
public interface Combos {

    Combo get(KeyMapping mapping);

    /** Sets the key and the modifier together. */
    void set(KeyMapping mapping, Combo combo, InputConstants.Key key);

    /** True on Fabric, where the mod also reads GTNH's combos while the keyboard is closed. */
    default boolean capturesWhenClosed() {
        return false;
    }
}
