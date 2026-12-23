package gtnhqol.visualkeyboard.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.visualkeyboard.Combo;
import gtnhqol.visualkeyboard.Combos;
import net.minecraft.client.KeyMapping;

/** GTNH's combos, which Fabric does not have, on top of KeyMappingMixin. */
final class FabricCombos implements Combos {

    @Override
    public Combo get(KeyMapping mapping) {
        return ((ComboKey) mapping).visualkeyboard$combo();
    }

    @Override
    public void set(KeyMapping mapping, Combo combo, InputConstants.Key key) {
        mapping.setKey(key);
        // a modifier key on its own modifier is just that key
        ((ComboKey) mapping).visualkeyboard$setCombo(combo.matches(key.getName()) ? Combo.NONE : combo);
    }

    @Override
    public boolean capturesWhenClosed() {
        return true;
    }
}
